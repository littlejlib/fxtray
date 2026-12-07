package littlejlib.fxtray.linux;

import java.lang.foreign.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static littlejlib.fxtray.linux.DBus.*;

/// What a panel does to a StatusNotifierItem, for SniTrial: read its properties, call its methods.
final class Panel {

    static Map<String, Object> getAll(Arena a, MemorySegment c, String item) throws Throwable {
        var call = Bus.call(a, item, Sni.PATH, "org.freedesktop.DBus.Properties", "GetAll");
        var m = new Msg(a);
        m.string(m.appending(call), Sni.ITEM);
        var reply = Bus.ask(a, c, call, 2000);
        var out = new LinkedHashMap<String, Object>();
        for (var entry : (List<?>) m.read(reply).getFirst()) out.put((String) ((List<?>) entry).get(0), ((List<?>) entry).get(1));
        message_unref.invokeExact(reply);
        return out;
    }

    static Object get(Arena a, MemorySegment c, String item, String property) throws Throwable {
        var call = Bus.call(a, item, Sni.PATH, "org.freedesktop.DBus.Properties", "Get");
        var m = new Msg(a);
        var it = m.appending(call);
        m.string(it, Sni.ITEM);
        m.string(it, property);
        var reply = Bus.ask(a, c, call, 2000);
        var value = m.read(reply).getFirst();
        message_unref.invokeExact(reply);
        return value;
    }

    static Object introspect(Arena a, MemorySegment c, String item) throws Throwable {
        var reply = Bus.ask(a, c, Bus.call(a, item, Sni.PATH, "org.freedesktop.DBus.Introspectable", "Introspect"), 2000);
        var value = new Msg(a).read(reply).getFirst();
        message_unref.invokeExact(reply);
        return value;
    }

    static void method(Arena a, MemorySegment c, String item, String member, int x, int y) throws Throwable {
        var call = Bus.call(a, item, Sni.PATH, Sni.ITEM, member);
        var m = new Msg(a);
        var it = m.appending(call);
        m.int32(it, x);
        m.int32(it, y);
        message_unref.invokeExact(Bus.ask(a, c, call, 2000));
    }

    static boolean fails(Attempt call) {
        try { call.run(); return false; } catch (Throwable e) { return true; }
    }

    private Panel() {}
}
