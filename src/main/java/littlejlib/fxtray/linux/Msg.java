package littlejlib.fxtray.linux;

import java.lang.foreign.*;
import java.util.ArrayList;
import java.util.List;

import static java.lang.foreign.ValueLayout.*;
import static littlejlib.fxtray.linux.DBus.*;

/// Writing and reading D-Bus message bodies with libdbus iterators, all memory in one arena.
final class Msg {

    final Arena a;

    Msg(Arena a) { this.a = a; }

    MemorySegment iter() { return a.allocate(ITER, 8); }

    MemorySegment appending(MemorySegment message) throws Throwable {
        var it = iter();
        iter_init_append.invokeExact(message, it);
        return it;
    }

    void string(MemorySegment it, String s) throws Throwable { text(it, STRING, s); }

    void path(MemorySegment it, String s) throws Throwable { text(it, OBJECT_PATH, s); }

    void text(MemorySegment it, int type, String s) throws Throwable {
        var p = a.allocate(ADDRESS);
        p.set(ADDRESS, 0, a.allocateFrom(s == null ? "" : s));
        check((int) iter_append_basic.invokeExact(it, type, p));
    }

    void int32(MemorySegment it, int v) throws Throwable { number(it, INT32, v); }

    void bool(MemorySegment it, boolean v) throws Throwable { number(it, BOOLEAN, v ? 1 : 0); }

    void number(MemorySegment it, int type, int v) throws Throwable {
        var p = a.allocate(JAVA_INT);
        p.set(JAVA_INT, 0, v);
        check((int) iter_append_basic.invokeExact(it, type, p));
    }

    MemorySegment open(MemorySegment it, int type, String signature) throws Throwable {
        var sub = iter();
        MemorySegment sig = signature == null ? NULL : a.allocateFrom(signature);
        check((int) iter_open_container.invokeExact(it, type, sig, sub));
        return sub;
    }

    void close(MemorySegment it, MemorySegment sub) throws Throwable { check((int) iter_close_container.invokeExact(it, sub)); }

    void bytes(MemorySegment it, byte[] b) throws Throwable {
        var array = open(it, ARRAY, "y");
        var pp = a.allocate(ADDRESS);
        pp.set(ADDRESS, 0, a.allocateFrom(JAVA_BYTE, b));
        check((int) iter_append_fixed_array.invokeExact(array, BYTE, pp, b.length));
        close(it, array);
    }

    /// a(iiay): every size of the icon.
    void pixmaps(MemorySegment it, List<Pixmap> icons) throws Throwable {
        var array = open(it, ARRAY, "(iiay)");
        for (var p : icons) {
            var s = open(array, STRUCT, null);
            int32(s, p.size());
            int32(s, p.size());
            bytes(s, p.bigEndian());
            close(array, s);
        }
        close(it, array);
    }

    /// (sa(iiay)ss): the tooltip as the spec wants it, icon name and pixmaps left empty.
    void tooltip(MemorySegment it, String title, String text) throws Throwable {
        var s = open(it, STRUCT, null);
        string(s, "");
        pixmaps(s, List.of());
        string(s, title);
        string(s, text);
        close(it, s);
    }

    /// The arguments of a message as Java values: String, Integer, Boolean, Byte, byte[], List
    /// (arrays, structs and dict entries), and a variant's content.
    List<Object> read(MemorySegment message) throws Throwable {
        var it = iter();
        var out = new ArrayList<Object>();
        if ((int) iter_init.invokeExact(message, it) == 0) return out;
        do { out.add(value(it)); } while ((int) iter_next.invokeExact(it) != 0);
        return out;
    }

    Object value(MemorySegment it) throws Throwable {
        var type = (int) iter_get_arg_type.invokeExact(it);
        var cell = a.allocate(8, 8);
        return switch (type) {
            case STRING, OBJECT_PATH -> { iter_get_basic.invokeExact(it, cell); yield DBus.string(cell.get(ADDRESS, 0)); }
            case INT32, UINT32 -> { iter_get_basic.invokeExact(it, cell); yield cell.get(JAVA_INT, 0); }
            case BOOLEAN -> { iter_get_basic.invokeExact(it, cell); yield cell.get(JAVA_INT, 0) != 0; }
            case BYTE -> { iter_get_basic.invokeExact(it, cell); yield cell.get(JAVA_BYTE, 0); }
            case ARRAY, STRUCT, DICT_ENTRY, VARIANT -> container(it, type);
            default -> null;
        };
    }

    Object container(MemorySegment it, int type) throws Throwable {
        var sub = iter();
        iter_recurse.invokeExact(it, sub);
        var inner = (int) iter_get_arg_type.invokeExact(sub);
        if (type == VARIANT) return value(sub);
        if (type == ARRAY && inner == BYTE) {
            var pp = a.allocate(ADDRESS);
            var n = a.allocate(JAVA_INT);
            iter_get_fixed_array.invokeExact(sub, pp, n);
            return pp.get(ADDRESS, 0).reinterpret(n.get(JAVA_INT, 0)).toArray(JAVA_BYTE);
        }
        var out = new ArrayList<Object>();
        if (inner == INVALID) return out;
        do { out.add(value(sub)); } while ((int) iter_next.invokeExact(sub) != 0);
        return out;
    }

    static void check(int ok) { if (ok == 0) throw new IllegalStateException("libdbus is out of memory"); }
}
