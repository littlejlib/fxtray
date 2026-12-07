package littlejlib.fxtray.linux;

import java.lang.foreign.*;
import java.util.List;

import static littlejlib.fxtray.linux.DBus.*;

/// The item's answers to the panel: org.freedesktop.DBus.Properties (Get, GetAll),
/// org.freedesktop.DBus.Introspectable, and the StatusNotifierItem methods.
final class SniAnswers {

    static int answer(Sni item, Arena a, MemorySegment message, String member) throws Throwable {
        var m = new Msg(a);
        var args = m.read(message);
        var reply = (MemorySegment) new_method_return.invokeExact(message);
        var it = m.appending(reply);
        switch (member == null ? "" : member) {
            case "Get" -> {
                if (args.size() < 2 || !property(item, m, it, String.valueOf(args.get(1)))) {
                    message_unref.invokeExact(reply);
                    var e = (MemorySegment) new_error.invokeExact(message, a.allocateFrom("org.freedesktop.DBus.Error.UnknownProperty"), a.allocateFrom("no such property"));
                    Bus.send(item.conn, e);
                    return HANDLED;
                }
            }
            case "GetAll" -> all(item, m, it);
            case "Introspect" -> m.string(it, Sni.introspection());
            case "Activate" -> item.listener.activate(coordinate(args, 0), coordinate(args, 1));
            case "ContextMenu", "SecondaryActivate" -> item.listener.menu(coordinate(args, 0), coordinate(args, 1));
            case "Scroll" -> {}
            default -> { message_unref.invokeExact(reply); return NOT_YET_HANDLED; }
        }
        Bus.send(item.conn, reply);
        return HANDLED;
    }

    static int coordinate(List<Object> args, int i) { return args.size() > i && args.get(i) instanceof Integer n ? n : 0; }

    static void all(Sni item, Msg m, MemorySegment it) throws Throwable {
        var dict = m.open(it, ARRAY, "{sv}");
        for (var p : Sni.PROPERTIES) {
            var entry = m.open(dict, DICT_ENTRY, null);
            m.string(entry, p);
            property(item, m, entry, p);
            m.close(dict, entry);
        }
        m.close(it, dict);
    }

    /// One property as a variant; false when there is no such property.
    static boolean property(Sni item, Msg m, MemorySegment it, String name) throws Throwable {
        switch (name) {
            case "Category" -> text(m, it, "ApplicationStatus");
            case "Id", "Title" -> text(m, it, item.id);
            case "Status" -> text(m, it, "Active");
            case "IconName", "OverlayIconName", "AttentionIconName" -> text(m, it, "");
            case "WindowId" -> { var v = m.open(it, VARIANT, "i"); m.int32(v, 0); m.close(it, v); }
            case "ItemIsMenu" -> { var v = m.open(it, VARIANT, "b"); m.bool(v, false); m.close(it, v); }
            case "IconPixmap" -> { var v = m.open(it, VARIANT, "a(iiay)"); m.pixmaps(v, item.icon); m.close(it, v); }
            case "ToolTip" -> { var v = m.open(it, VARIANT, "(sa(iiay)ss)"); m.tooltip(v, item.id, item.tip); m.close(it, v); }
            default -> { return false; }
        }
        return true;
    }

    static void text(Msg m, MemorySegment it, String s) throws Throwable {
        var v = m.open(it, VARIANT, "s");
        m.string(v, s);
        m.close(it, v);
    }

    private SniAnswers() {}
}
