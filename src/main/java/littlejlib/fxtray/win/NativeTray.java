package littlejlib.fxtray.win;

import java.lang.foreign.*;
import java.lang.invoke.*;
import java.util.Queue;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static littlejlib.fxtray.win.Nid.*;
import static littlejlib.fxtray.win.Win32.*;

/// A notification-area icon on Windows through FFM. One daemon thread owns a hidden top-level
/// window (not message-only, which never hears Explorer's TaskbarCreated broadcast) and its message
/// loop; every Shell_NotifyIcon call runs on that thread, posted there from any other.
/// The icon is uID 1 with no GUID, so Windows keeps the app's own "show on the taskbar" choice.
public final class NativeTray {

    static final int CALLBACK = 0x8001, WAKE = 0x8002, WM_DESTROY = 0x2, WM_CLOSE = 0x10, WM_ENDSESSION = 0x16,
        WM_SETTINGCHANGE = 0x1A, WM_DISPLAYCHANGE = 0x7E, WM_CONTEXTMENU = 0x7B, WM_RBUTTONUP = 0x205, WM_DPICHANGED = 0x2E0,
        NIN_SELECT = 0x400, NIN_KEYSELECT = 0x401, NIN_BALLOONHIDE = 0x403, NIN_BALLOONTIMEOUT = 0x404, NIN_BALLOONUSERCLICK = 0x405;
    static final AtomicInteger COUNT = new AtomicInteger();
    static final MethodHandle PROC;
    static {
        try {
            PROC = MethodHandles.lookup().findVirtual(NativeTray.class, "proc",
                MethodType.methodType(long.class, MemorySegment.class, int.class, long.class, long.class));
        } catch (ReflectiveOperationException e) { throw new ExceptionInInitializerError(e); }
    }

    final TrayListener listener;
    final Queue<Runnable> tasks = new ConcurrentLinkedQueue<>();
    volatile long hwnd;
    Nid nid;
    int taskbarCreated, size;
    boolean light, added;
    long keySelectAt, rightUpAt;

    public NativeTray(TrayListener listener) { this.listener = listener; }

    /// Starts the tray thread and adds the icon; false when it could not be added within 5 s.
    public boolean start(NativeIcon icon, String tooltip) {
        var ready = new CompletableFuture<Boolean>();
        var thread = new Thread(() -> run(ready, icon, tooltip), "fxtray-" + COUNT.incrementAndGet());
        thread.setDaemon(true);
        thread.start();
        try { return ready.get(5, TimeUnit.SECONDS); }
        catch (Exception e) { return false; }
    }

    public void icon(NativeIcon icon) { post(() -> { nid.icon(icon.handle); if (added) modify(NIF_ICON); }); }

    public void tooltip(String text) { post(() -> { nid.tip(text); if (added) modify(NIF_TIP); }); }

    /// A balloon (a notification on Windows 10 and 11). `icon` null: the standard information icon.
    public void balloon(String title, String text, boolean quiet, NativeIcon icon) {
        var flags = (icon == null ? NIIF_INFO : NIIF_USER | NIIF_LARGE_ICON) | (quiet ? NIIF_NOSOUND : 0);
        post(() -> { nid.balloon(title, text, flags, icon == null ? NULL : icon.handle); if (added) modify(NIF_INFO); });
    }

    /// Gives the keyboard focus back to the notification area, e.g. after Esc in a menu opened from it.
    public void focus() { post(() -> { if (added) nid.send(NIM_SETFOCUS, 0); }); }

    /// Takes the icon away and ends the thread.
    public void remove() {
        var h = hwnd;
        if (h != 0) try { var r = (int) PostMessageW.invokeExact(handle(h), WM_CLOSE, 0L, 0L); } catch (Throwable ignored) {}
    }

    public boolean isShowing() { return hwnd != 0 && added; }

    void post(Task task) {
        tasks.add(() -> { try { task.run(); } catch (Throwable t) { report(t); } });
        var h = hwnd;
        if (h != 0) try { var r = (int) PostMessageW.invokeExact(handle(h), WAKE, 0L, 0L); } catch (Throwable ignored) {}
    }

    void drain() { for (Runnable r; (r = tasks.poll()) != null; ) r.run(); }

    void run(CompletableFuture<Boolean> ready, NativeIcon icon, String tooltip) {
        var hook = new Thread(() -> { var h = hwnd; if (h != 0) Nid.delete(h); }, "fxtray-exit");
        try (var a = Arena.ofConfined()) {
            var previous = (MemorySegment) SetThreadDpiAwarenessContext.invokeExact(handle(-4L));
            var name = wide(a, "littlejlib.fxtray." + COUNT.get() + "." + System.identityHashCode(this));
            var module = (MemorySegment) GetModuleHandleW.invokeExact(NULL);
            var w = window(a, name, module);
            taskbarCreated = (int) RegisterWindowMessageW.invokeExact(wide(a, "TaskbarCreated"));
            nid = new Nid(a, w, CALLBACK).icon(icon.handle).tip(tooltip);
            size = Geometry.iconSize();
            light = Geometry.lightTaskbar();
            hwnd = w.address();
            Runtime.getRuntime().addShutdownHook(hook);
            ready.complete(add());
            drain();
            loop(a);
            var u = (int) UnregisterClassW.invokeExact(name, module);
        } catch (Throwable t) {
            ready.complete(false);
            report(t);
        } finally {
            hwnd = 0;
            added = false;
            try { Runtime.getRuntime().removeShutdownHook(hook); } catch (IllegalStateException | IllegalArgumentException ignored) {}
        }
    }

    MemorySegment window(Arena a, MemorySegment name, MemorySegment module) throws Throwable {
        var proc = LINKER.upcallStub(PROC.bindTo(this), FunctionDescriptor.of(L, P, I, L, L), a);
        var wc = a.allocate(80, 8);
        wc.set(I, 0, 80);
        wc.set(P, 8, proc);
        wc.set(P, 24, module);
        wc.set(P, 64, name);
        if ((short) RegisterClassExW.invokeExact(wc) == 0) throw new IllegalStateException("RegisterClassExW failed");
        var w = (MemorySegment) CreateWindowExW.invokeExact(0x80, name, name, 0x80000000, 0, 0, 0, 0, NULL, NULL, module, NULL);
        if (w.equals(NULL)) throw new IllegalStateException("CreateWindowExW failed");
        return w;
    }

    void loop(Arena a) throws Throwable {
        var msg = a.allocate(48, 8);
        while ((int) GetMessageW.invokeExact(msg, NULL, 0, 0) > 0) {
            var t = (int) TranslateMessage.invokeExact(msg);
            var d = (long) DispatchMessageW.invokeExact(msg);
        }
    }

    long proc(MemorySegment h, int msg, long w, long l) {
        try {
            if (msg == CALLBACK) { callback((int) (l & 0xFFFF), (short) w, (short) (w >> 16)); return 0; }
            if (msg == WAKE) { drain(); return 0; }
            if (msg == taskbarCreated && taskbarCreated != 0) { added = false; add(); restyle(); return 0; }
            switch (msg) {
                case WM_SETTINGCHANGE, WM_DISPLAYCHANGE, WM_DPICHANGED -> restyle();
                case WM_ENDSESSION -> { if (w != 0 && added) added = !nid.send(NIM_DELETE, 0); }
                case WM_CLOSE -> { var d = (int) DestroyWindow.invokeExact(h); return 0; }
                case WM_DESTROY -> { if (added) nid.send(NIM_DELETE, 0); added = false; PostQuitMessage.invokeExact(0); return 0; }
                default -> {}
            }
            return (long) DefWindowProcW.invokeExact(h, msg, w, l);
        } catch (Throwable t) {
            report(t);
            return 0;
        }
    }

    void callback(int event, int x, int y) {
        var now = System.nanoTime() / 1_000_000;
        switch (event) {
            case NIN_SELECT -> listener.click(Geometry.anchor(handle(hwnd), x, y));
            case NIN_KEYSELECT -> {
                if (now - keySelectAt > 500) listener.menu(Geometry.anchor(handle(hwnd), x, y), true);
                keySelectAt = now;
            }
            case WM_RBUTTONUP -> rightUpAt = now;
            case WM_CONTEXTMENU -> listener.menu(Geometry.anchor(handle(hwnd), x, y), now - rightUpAt > 400);
            case NIN_BALLOONUSERCLICK -> listener.balloon(true);
            case NIN_BALLOONTIMEOUT, NIN_BALLOONHIDE -> listener.balloon(false);
            default -> {}
        }
    }

    /// NIM_ADD, or NIM_MODIFY when the icon is still there (a TaskbarCreated without an Explorer restart).
    boolean add() throws Throwable {
        var all = NIF_MESSAGE | NIF_ICON | NIF_TIP | NIF_SHOWTIP;
        added = nid.send(NIM_ADD, all) || nid.send(NIM_MODIFY, all);
        if (added) nid.version(NOTIFYICON_VERSION_4).send(NIM_SETVERSION, 0);
        return added;
    }

    void modify(int flags) throws Throwable { nid.send(NIM_MODIFY, flags | NIF_SHOWTIP); }

    void restyle() {
        var s = Geometry.iconSize();
        var lt = Geometry.lightTaskbar();
        if (s == size && lt == light) return;
        size = s;
        light = lt;
        listener.restyle(s, lt);
    }

    static void report(Throwable t) {
        System.err.println("[fxtray] " + t);
        t.printStackTrace();
    }
}
