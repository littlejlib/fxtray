package littlejlib.fxtray.mac;

import java.lang.foreign.*;
import java.lang.invoke.*;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static java.lang.foreign.ValueLayout.*;
import static littlejlib.fxtray.mac.Objc.*;

/// A menu-bar status item on macOS through the Objective-C runtime and FFM, no java.awt. Every call
/// runs on the main thread, which on macOS is JavaFX's thread. Clicks reach a target object of a
/// class made at run time, whose action method is an FFM upcall.
public final class MacTray {

    static final long LEFT_UP = 1L << 2, RIGHT_UP = 1L << 4, CONTROL = 1L << 18;
    static final long RIGHT_MOUSE_UP_TYPE = 4;
    static final Map<Long, MacTray> BY_TARGET = new ConcurrentHashMap<>();
    static MemorySegment targetClass;

    final MacListener listener;
    MemorySegment item = NULL, button = NULL, target = NULL;

    public MacTray(MacListener listener) { this.listener = listener; }

    /// Puts the item in the menu bar: a PNG drawn at twice `points` for a Retina bar. Main thread.
    public boolean start(byte[] png, double points, String tooltip) {
        try {
            var bar = call(cls("NSStatusBar"), "systemStatusBar");
            item = (MemorySegment) sendDouble.invokeExact(bar, sel("statusItemWithLength:"), -1.0);
            if (item.equals(NULL)) return false;
            call(item, "retain");
            button = call(item, "button");
            target = call(call(targetClass(), "alloc"), "init");
            BY_TARGET.put(target.address(), this);
            tell(button, "setTarget:", target);
            tell(button, "setAction:", sel("fxtrayClicked:"));
            var mask = (long) sendLongArg.invokeExact(button, sel("sendActionOn:"), LEFT_UP | RIGHT_UP);
            icon(png, points);
            tooltip(tooltip);
            return true;
        } catch (Throwable t) { report(t); return false; }
    }

    public void icon(byte[] png, double points) {
        try (var a = Arena.ofConfined()) {
            var data = (MemorySegment) sendBytes.invokeExact(cls("NSData"), sel("dataWithBytes:length:"), a.allocateFrom(JAVA_BYTE, png), (long) png.length);
            var image = call(call(cls("NSImage"), "alloc"), "initWithData:", data);
            var size = a.allocate(SIZE);
            size.set(JAVA_DOUBLE, 0, points);
            size.set(JAVA_DOUBLE, 8, points);
            sendVoidSize.invokeExact(image, sel("setSize:"), size);
            tell(button, "setImage:", image);
            tell(image, "release");
        } catch (Throwable t) { report(t); }
    }

    public void tooltip(String text) {
        try { tell(button, "setToolTip:", string(text)); } catch (Throwable t) { report(t); }
    }

    public void remove() {
        try {
            if (item.equals(NULL)) return;
            tell(call(cls("NSStatusBar"), "systemStatusBar"), "removeStatusItem:", item);
            tell(item, "release");
            BY_TARGET.remove(target.address());
            item = NULL;
        } catch (Throwable t) { report(t); }
    }

    /// The button's place on screen, in points with a top-left origin; null before the bar shows it.
    public double[] frame() {
        try (var a = Arena.ofConfined()) {
            var window = call(button, "window");
            if (window.equals(NULL)) return null;
            var r = (MemorySegment) sendRect.invokeExact((SegmentAllocator) a, window, sel("frame"));
            var screen = (MemorySegment) sendRect.invokeExact((SegmentAllocator) a, call(call(cls("NSScreen"), "screens"), "firstObject"), sel("frame"));
            var x = r.get(JAVA_DOUBLE, 0);
            var y = r.get(JAVA_DOUBLE, 8);
            var w = r.get(JAVA_DOUBLE, 16);
            var h = r.get(JAVA_DOUBLE, 24);
            return new double[] { x, screen.get(JAVA_DOUBLE, 24) - y - h, w, h };
        } catch (Throwable t) { report(t); return null; }
    }

    /// Whether the menu bar is dark (the app's effective appearance is a dark one).
    public static boolean darkMenuBar() {
        try { return String.valueOf(text(call(call(app(), "effectiveAppearance"), "name"))).contains("Dark"); }
        catch (Throwable t) { return false; }
    }

    /// Lets the app take the keyboard, so the menu window it shows next gets the keys.
    public static void activate() {
        try { sendVoidBool.invokeExact(app(), sel("activateIgnoringOtherApps:"), (byte) 1); } catch (Throwable t) { report(t); }
    }

    static MemorySegment app() throws Throwable { return call(cls("NSApplication"), "sharedApplication"); }

    void clicked() throws Throwable {
        var event = call(app(), "currentEvent");
        var right = false;
        if (!event.equals(NULL)) {
            var type = (long) sendLong.invokeExact(event, sel("type"));
            var flags = (long) sendLong.invokeExact(event, sel("modifierFlags"));
            right = type == RIGHT_MOUSE_UP_TYPE || (flags & CONTROL) != 0;
        }
        var f = frame();
        if (f == null) f = new double[] { 0, 0, 1, 1 };
        if (right) listener.menu(f[0], f[1], f[2], f[3]); else listener.click(f[0], f[1], f[2], f[3]);
    }

    /// The action method of the target class: fxtrayClicked:(id)sender.
    static void action(MemorySegment self, MemorySegment cmd, MemorySegment sender) {
        try {
            var tray = BY_TARGET.get(self.address());
            if (tray != null) tray.clicked();
        } catch (Throwable t) { report(t); }
    }

    static synchronized MemorySegment targetClass() throws Throwable {
        if (targetClass != null) return targetClass;
        try (var a = Arena.ofConfined()) {
            var c = (MemorySegment) allocateClassPair.invokeExact(cls("NSObject"), a.allocateFrom("LittlejlibFxtrayTarget"), 0L);
            if (c.equals(NULL)) return targetClass = cls("LittlejlibFxtrayTarget");
            var h = MethodHandles.lookup().findStatic(MacTray.class, "action", MethodType.methodType(void.class, MemorySegment.class, MemorySegment.class, MemorySegment.class));
            var imp = LINKER.upcallStub(h, FunctionDescriptor.ofVoid(P, P, P), Arena.global());
            var added = (byte) addMethod.invokeExact(c, sel("fxtrayClicked:"), imp, a.allocateFrom("v@:@"));
            registerClassPair.invokeExact(c);
            return targetClass = c;
        }
    }

    static void report(Throwable t) {
        System.err.println("[fxtray] " + t);
        t.printStackTrace();
    }
}
