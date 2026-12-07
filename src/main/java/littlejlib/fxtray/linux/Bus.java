package littlejlib.fxtray.linux;

import java.lang.foreign.*;

import static java.lang.foreign.ValueLayout.*;
import static littlejlib.fxtray.linux.DBus.*;

/// The session bus through libdbus: a private connection, names, match rules, sending.
final class Bus {

    static final int PRIMARY_OWNER = 1;

    /// A private connection to the session bus; it never ends the process when the bus goes away.
    static MemorySegment open(Arena a) throws Throwable {
        var ok = (int) threads_init_default.invokeExact();
        var err = error(a);
        var c = (MemorySegment) bus_get_private.invokeExact(BUS_SESSION, err);
        failure(err, "no session bus");
        if (c.equals(NULL)) throw new IllegalStateException("no session bus");
        set_exit_on_disconnect.invokeExact(c, 0);
        return c;
    }

    static boolean own(Arena a, MemorySegment c, String name) throws Throwable {
        var err = error(a);
        var r = (int) bus_request_name.invokeExact(c, a.allocateFrom(name), NAME_DO_NOT_QUEUE, err);
        failure(err, "could not own " + name);
        return r == PRIMARY_OWNER;
    }

    static boolean hasOwner(Arena a, MemorySegment c, String name) throws Throwable {
        var err = error(a);
        var r = (int) bus_name_has_owner.invokeExact(c, a.allocateFrom(name), err);
        failure(err, "could not ask for " + name);
        return r != 0;
    }

    static void match(Arena a, MemorySegment c, String rule) throws Throwable {
        var err = error(a);
        bus_add_match.invokeExact(c, a.allocateFrom(rule), err);
        failure(err, "could not add the match " + rule);
    }

    static MemorySegment call(Arena a, String destination, String path, String iface, String member) throws Throwable {
        var m = (MemorySegment) new_method_call.invokeExact(a.allocateFrom(destination), a.allocateFrom(path), a.allocateFrom(iface), a.allocateFrom(member));
        if (m.equals(NULL)) throw new IllegalStateException("libdbus is out of memory");
        return m;
    }

    /// Sends and lets go of the message.
    static void send(MemorySegment c, MemorySegment message) throws Throwable {
        var ok = (int) DBus.send.invokeExact(c, message, NULL);
        flush.invokeExact(c);
        message_unref.invokeExact(message);
    }

    /// Sends and waits for the reply (the caller unrefs it); throws with the bus's own error text.
    static MemorySegment ask(Arena a, MemorySegment c, MemorySegment message, int millis) throws Throwable {
        var err = error(a);
        var reply = (MemorySegment) send_with_reply_and_block.invokeExact(c, message, millis, err);
        message_unref.invokeExact(message);
        failure(err, "no reply");
        return reply;
    }

    static void shut(MemorySegment c) {
        try {
            close.invokeExact(c);
            connection_unref.invokeExact(c);
        } catch (Throwable ignored) {}
    }

    static MemorySegment error(Arena a) throws Throwable {
        var e = a.allocate(ERROR_SIZE, 8);
        error_init.invokeExact(e);
        return e;
    }

    static void failure(MemorySegment err, String what) throws Throwable {
        if ((int) error_is_set.invokeExact(err) == 0) return;
        var text = what + ": " + string(err.get(ADDRESS, 0)) + " " + string(err.get(ADDRESS, 8));
        error_free.invokeExact(err);
        throw new IllegalStateException(text);
    }

    private Bus() {}
}
