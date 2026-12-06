package littlejlib.fxtray.win;

import java.lang.foreign.*;

import static java.lang.foreign.ValueLayout.*;
import static littlejlib.fxtray.win.Win32.*;

/// Windows' foreground, for a window the user has just asked for (a tray menu): Windows refuses it
/// to a window that pops up by itself, so the calling thread joins the foreground thread's input for
/// a moment, the way launchers do; if Windows still refuses, SwitchToThisWindow (what Alt+Tab uses).
public final class Foreground {

    /// Our own top-level window with exactly this title, or 0. A JavaFX Stage's window is found by
    /// giving it a title no other window has.
    public static long window(String title) {
        try (var a = Arena.ofConfined()) {
            var me = (int) GetCurrentProcessId.invokeExact();
            var name = wide(a, title);
            var pid = a.allocate(JAVA_INT);
            var h = NULL;
            while (!(h = (MemorySegment) FindWindowExW.invokeExact(NULL, h, NULL, name)).equals(NULL)) {
                var t = (int) GetWindowThreadProcessId.invokeExact(h, pid);
                if (pid.get(JAVA_INT, 0) == me) return h.address();
            }
            return 0;
        } catch (Throwable t) { return 0; }
    }

    /// Makes the window the one the keyboard types into; false when Windows refused.
    public static boolean bring(long window) {
        if (window == 0) return false;
        try {
            var h = handle(window);
            var fg = (MemorySegment) GetForegroundWindow.invokeExact();
            if (fg.address() == window) return true;
            var me = (int) GetCurrentThreadId.invokeExact();
            var them = fg.equals(NULL) ? 0 : (int) GetWindowThreadProcessId.invokeExact(fg, NULL);
            var joined = them != 0 && them != me && (int) AttachThreadInput.invokeExact(me, them, 1) != 0;
            try {
                var top = (int) BringWindowToTop.invokeExact(h);
                var set = (int) SetForegroundWindow.invokeExact(h);
            } finally {
                if (joined) { var off = (int) AttachThreadInput.invokeExact(me, them, 0); }
            }
            if (isForeground(window)) return true;
            SwitchToThisWindow.invokeExact(h, 1);
            return isForeground(window);
        } catch (Throwable t) { return false; }
    }

    public static boolean isForeground(long window) {
        try { return ((MemorySegment) GetForegroundWindow.invokeExact()).address() == window; }
        catch (Throwable t) { return false; }
    }

    /// Whether the key (a VK_ code, 0x0D for Enter) is held down right now.
    public static boolean keyDown(int vk) {
        try { return ((short) GetAsyncKeyState.invokeExact(vk) & 0x8000) != 0; }
        catch (Throwable t) { return false; }
    }

    private Foreground() {}
}
