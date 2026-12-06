package littlejlib.fxtray.win;

import java.lang.foreign.*;

import static java.lang.foreign.ValueLayout.*;
import static littlejlib.fxtray.win.Win32.*;

/// What Windows says about the taskbar: the tray icon's pixel size, light or dark, its edge,
/// and where an icon is. Any thread; physical pixels on a thread that is DPI aware per monitor.
public final class Geometry {

    static final int SM_CXICON = 11, SM_CXSMICON = 49, ABM_GETTASKBARPOS = 5, MONITOR_DEFAULTTONEAREST = 2, RRF_RT_REG_DWORD = 0x10;
    static final long HKEY_CURRENT_USER = 0xFFFFFFFF80000001L;

    /// The pixel size of a notification-area icon at the taskbar's DPI: 16 at 100 %, 20 at 125 %.
    public static int iconSize() { return metric(SM_CXSMICON, 16); }

    /// The pixel size of a large icon at the taskbar's DPI, used in balloons.
    public static int largeIconSize() { return metric(SM_CXICON, 32); }

    static int metric(int index, int fallback) {
        try (var a = Arena.ofConfined()) {
            var bar = (MemorySegment) FindWindowW.invokeExact(wide(a, "Shell_TrayWnd"), NULL);
            var dpi = bar.equals(NULL) ? 96 : (int) GetDpiForWindow.invokeExact(bar);
            var v = (int) GetSystemMetricsForDpi.invokeExact(index, dpi <= 0 ? 96 : dpi);
            return v > 0 ? v : fallback;
        } catch (Throwable t) { return fallback; }
    }

    /// Whether the taskbar is light (Settings, Personalisation, Colours, "Windows mode").
    public static boolean lightTaskbar() {
        try (var a = Arena.ofConfined()) {
            var data = a.allocate(JAVA_INT);
            var size = a.allocate(JAVA_INT);
            size.set(JAVA_INT, 0, 4);
            var r = (int) RegGetValueW.invokeExact(handle(HKEY_CURRENT_USER), wide(a, "Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize"),
                wide(a, "SystemUsesLightTheme"), RRF_RT_REG_DWORD, NULL, data, size);
            return r == 0 && data.get(JAVA_INT, 0) != 0;
        } catch (Throwable t) { return false; }
    }

    static Anchor anchor(MemorySegment hwnd, int x, int y) {
        try (var a = Arena.ofConfined()) {
            var icon = iconRect(a, hwnd, x, y);
            var bar = a.allocate(48, 8);
            bar.set(JAVA_INT, 0, 48);
            var found = (long) SHAppBarMessage.invokeExact(ABM_GETTASKBARPOS, bar) != 0;
            var edge = found ? Edge.of(bar.get(JAVA_INT, 20)) : Edge.UNKNOWN;
            var r = a.allocate(16, 4);
            r.set(JAVA_INT, 0, icon.left()); r.set(JAVA_INT, 4, icon.top()); r.set(JAVA_INT, 8, icon.right()); r.set(JAVA_INT, 12, icon.bottom());
            var monitor = (MemorySegment) MonitorFromRect.invokeExact(r, MONITOR_DEFAULTTONEAREST);
            var info = a.allocate(40, 4);
            info.set(JAVA_INT, 0, 40);
            var ok = (int) GetMonitorInfoW.invokeExact(monitor, info) != 0;
            var dx = a.allocate(JAVA_INT);
            var dy = a.allocate(JAVA_INT);
            var dpi = (int) GetDpiForMonitor.invokeExact(monitor, 0, dx, dy) == 0 ? dx.get(JAVA_INT, 0) : 96;
            var mon = ok ? Rect.of(info, 4) : icon;
            var work = ok ? Rect.of(info, 20) : icon;
            return new Anchor(icon, edge, mon, work, dpi);
        } catch (Throwable t) {
            var p = Rect.at(x, y);
            return new Anchor(p, Edge.UNKNOWN, p, p, 96);
        }
    }

    /// The icon's rectangle; the point of the event when Windows cannot say.
    static Rect iconRect(Arena a, MemorySegment hwnd, int x, int y) throws Throwable {
        var id = a.allocate(40, 8);
        id.set(JAVA_INT, 0, 40);
        id.set(ADDRESS, 8, hwnd);
        id.set(JAVA_INT, 16, Nid.ID);
        var r = a.allocate(16, 4);
        var hr = (int) Shell_NotifyIconGetRect.invokeExact(id, r);
        return hr == 0 ? Rect.of(r, 0) : Rect.at(x, y);
    }

    private Geometry() {}
}
