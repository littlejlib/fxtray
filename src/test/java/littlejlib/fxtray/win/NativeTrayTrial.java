package littlejlib.fxtray.win;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static littlejlib.fxtray.win.Win32.*;

/// A live run of the native layer on this desktop's real taskbar, about ten seconds: the icon goes up,
/// Windows is asked where it is, 100 icon changes are timed, a TaskbarCreated is sent to our own window,
/// one quiet balloon shows, and the icon is taken away and checked gone. Prints what it saw; not a unit test.
///     mvn test-compile, then java --enable-native-access=ALL-UNNAMED -cp target/classes;target/test-classes littlejlib.fxtray.win.NativeTrayTrial
public final class NativeTrayTrial implements TrayListener {

    public static void main(String[] args) throws Throwable {
        var size = Geometry.iconSize();
        System.out.println("icon size " + size + " px, large " + Geometry.largeIconSize() + " px, light taskbar " + Geometry.lightTaskbar());
        var frames = new NativeIcon[10];
        for (var i = 0; i < frames.length; i++) frames[i] = NativeIcon.argb(disc(size, 0xFF000000 | (i * 25) << 16 | 0x6699), size, size);
        var tray = new NativeTray(new NativeTrayTrial());
        var t0 = System.nanoTime();
        System.out.println("started " + tray.start(frames[0], "fxtray trial") + " in " + (System.nanoTime() - t0) / 1_000_000 + " ms");
        var hwnd = tray.hwnd;
        System.out.println("anchor " + Geometry.anchor(handle(hwnd), 0, 0));

        var done = new CountDownLatch(1);
        t0 = System.nanoTime();
        for (var i = 0; i < 100; i++) tray.icon(frames[i % frames.length]);
        tray.post(done::countDown);
        done.await(10, TimeUnit.SECONDS);
        System.out.println("100 icon changes in " + (System.nanoTime() - t0) / 1_000_000 + " ms");

        var again = new CountDownLatch(1);
        var r = (int) PostMessageW.invokeExact(handle(hwnd), tray.taskbarCreated, 0L, 0L);
        tray.post(again::countDown);
        again.await(5, TimeUnit.SECONDS);
        System.out.println("after a TaskbarCreated: still showing " + tray.isShowing());

        tray.balloon("fxtray trial", "A test balloon; it goes away by itself.", true, frames[3]);
        Thread.sleep(4000);

        tray.remove();
        for (var i = 0; i < 50 && tray.hwnd != 0; i++) Thread.sleep(20);
        try (var a = Arena.ofConfined()) {
            var id = a.allocate(40, 8);
            id.set(I, 0, 40);
            id.set(P, 8, handle(hwnd));
            id.set(I, 16, Nid.ID);
            var hr = (int) Shell_NotifyIconGetRect.invokeExact(id, a.allocate(16, 4));
            System.out.println("after remove: thread ended " + (tray.hwnd == 0) + ", Windows still knows the icon " + (hr == 0));
        }
        for (var f : frames) f.close();
    }

    static int[] disc(int size, int argb) {
        var px = new int[size * size];
        var c = (size - 1) / 2.0;
        for (var y = 0; y < size; y++) for (var x = 0; x < size; x++) if (Math.hypot(x - c, y - c) <= c) px[y * size + x] = argb;
        return px;
    }

    @Override public void click(Anchor at) { System.out.println("click " + at); }
    @Override public void menu(Anchor at, boolean keyboard) { System.out.println("menu keyboard=" + keyboard + " " + at); }
    @Override public void balloon(boolean clicked) { System.out.println("balloon clicked=" + clicked); }
    @Override public void restyle(int size, boolean light) { System.out.println("restyle " + size + " light=" + light); }
}
