package littlejlib.fxtray.linux;

import java.lang.foreign.*;

import static littlejlib.fxtray.linux.DBus.*;

/// Desktop notifications (org.freedesktop.Notifications): the Linux side of a tray balloon, with one
/// default action so that a click on it comes back as ActionInvoked with its id.
final class Notices {

    static final String NAME = "org.freedesktop.Notifications", PATH = "/org/freedesktop/Notifications";

    /// The id the notification server gave it, or 0 when there is no server.
    static int send(MemorySegment c, String app, String title, String text, boolean quiet) throws Throwable {
        try (var a = Arena.ofConfined()) {
            if (!Bus.hasOwner(a, c, NAME)) return 0;
            var call = Bus.call(a, NAME, PATH, NAME, "Notify");
            var m = new Msg(a);
            var it = m.appending(call);
            m.string(it, app);
            m.number(it, UINT32, 0);
            m.string(it, "");
            m.string(it, title);
            m.string(it, text);
            var actions = m.open(it, ARRAY, "s");
            m.string(actions, "default");
            m.string(actions, "Open");
            m.close(it, actions);
            var hints = m.open(it, ARRAY, "{sv}");
            var entry = m.open(hints, DICT_ENTRY, null);
            m.string(entry, "suppress-sound");
            var v = m.open(entry, VARIANT, "b");
            m.bool(v, quiet);
            m.close(entry, v);
            m.close(hints, entry);
            m.close(it, hints);
            m.int32(it, -1);
            var reply = Bus.ask(a, c, call, 2000);
            var id = m.read(reply).getFirst();
            message_unref.invokeExact(reply);
            return id instanceof Integer n ? n : 0;
        }
    }

    private Notices() {}
}
