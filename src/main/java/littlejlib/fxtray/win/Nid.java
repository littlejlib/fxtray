package littlejlib.fxtray.win;

import java.lang.foreign.*;
import java.nio.charset.StandardCharsets;

import static java.lang.foreign.ValueLayout.*;

/// NOTIFYICONDATAW, the 976-byte x64 (and arm64) layout, written by hand. NidTest checks every
/// offset against a MemoryLayout built from the C declaration.
final class Nid {

    static final int
        SIZE = 976, HWND = 8, UID = 16, FLAGS = 20, CALLBACK = 24, ICON = 32, TIP = 40, STATE = 296, STATE_MASK = 300,
        INFO = 304, VERSION = 816, INFO_TITLE = 820, INFO_FLAGS = 948, GUID = 952, BALLOON_ICON = 968;
    static final int
        NIM_ADD = 0, NIM_MODIFY = 1, NIM_DELETE = 2, NIM_SETFOCUS = 3, NIM_SETVERSION = 4,
        NIF_MESSAGE = 0x1, NIF_ICON = 0x2, NIF_TIP = 0x4, NIF_INFO = 0x10, NIF_SHOWTIP = 0x80,
        NIIF_INFO = 0x1, NIIF_USER = 0x4, NIIF_NOSOUND = 0x10, NIIF_LARGE_ICON = 0x20,
        NOTIFYICON_VERSION_4 = 4, ID = 1,
        TIP_CHARS = 128, INFO_CHARS = 256, TITLE_CHARS = 64;

    final MemorySegment s;

    Nid(Arena arena, MemorySegment hwnd, int callback) {
        s = arena.allocate(SIZE, 8);
        s.set(JAVA_INT, 0, SIZE);
        s.set(ADDRESS, HWND, hwnd);
        s.set(JAVA_INT, UID, ID);
        s.set(JAVA_INT, CALLBACK, callback);
    }

    Nid icon(MemorySegment hicon) { s.set(ADDRESS, ICON, hicon); return this; }

    Nid tip(String text) { text(s, TIP, TIP_CHARS, text); return this; }

    Nid version(int v) { s.set(JAVA_INT, VERSION, v); return this; }

    Nid balloon(String title, String text, int flags, MemorySegment hicon) {
        text(s, INFO_TITLE, TITLE_CHARS, title);
        text(s, INFO, INFO_CHARS, text);
        s.set(JAVA_INT, INFO_FLAGS, flags);
        s.set(ADDRESS, BALLOON_ICON, hicon);
        return this;
    }

    boolean send(int message, int flags) throws Throwable {
        s.set(JAVA_INT, FLAGS, flags);
        return (int) Win32.Shell_NotifyIconW.invokeExact(message, s) != 0;
    }

    /// At most `chars - 1` characters and the terminating zero; the rest of the field is left as it is.
    static void text(MemorySegment s, long offset, int chars, String text) {
        var t = text == null ? "" : text.length() < chars ? text : text.substring(0, chars - 2) + "…";
        var bytes = t.getBytes(StandardCharsets.UTF_16LE);
        MemorySegment.copy(MemorySegment.ofArray(bytes), 0, s, offset, bytes.length);
        s.set(JAVA_SHORT, offset + bytes.length, (short) 0);
    }

    /// A NOTIFYICONDATAW of its own, enough for NIM_DELETE from any thread (the shutdown hook).
    static boolean delete(long hwnd) {
        try (var a = Arena.ofConfined()) {
            var n = a.allocate(SIZE, 8);
            n.set(JAVA_INT, 0, SIZE);
            n.set(ADDRESS, HWND, Win32.handle(hwnd));
            n.set(JAVA_INT, UID, ID);
            return (int) Win32.Shell_NotifyIconW.invokeExact(NIM_DELETE, n) != 0;
        } catch (Throwable t) { return false; }
    }
}
