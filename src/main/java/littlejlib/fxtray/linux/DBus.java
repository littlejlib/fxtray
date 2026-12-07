package littlejlib.fxtray.linux;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;

import static java.lang.foreign.ValueLayout.*;

/// The libdbus-1 calls of the StatusNotifierItem, as downcall handles. Loaded only on Linux.
/// Messages are read and written with iterators, never with libdbus's variadic helpers.
final class DBus {

    static final Linker LINKER = Linker.nativeLinker();
    static final MemorySegment NULL = MemorySegment.NULL;
    static final SymbolLookup LIB = SymbolLookup.libraryLookup("libdbus-1.so.3", Arena.global());
    static final AddressLayout P = ADDRESS;
    static final ValueLayout.OfInt I = JAVA_INT;

    static final int
        BUS_SESSION = 0, NAME_DO_NOT_QUEUE = 4, HANDLED = 0, NOT_YET_HANDLED = 1,
        METHOD_CALL = 1, METHOD_RETURN = 2, ERROR = 3, SIGNAL = 4,
        INVALID = 0, BYTE = 'y', BOOLEAN = 'b', INT32 = 'i', UINT32 = 'u', STRING = 's', OBJECT_PATH = 'o',
        ARRAY = 'a', VARIANT = 'v', STRUCT = 'r', DICT_ENTRY = 'e',
        ITER = 128, ERROR_SIZE = 64;

    static final MethodHandle
        error_init = fn("dbus_error_init", null, P),
        error_is_set = fn("dbus_error_is_set", I, P),
        error_free = fn("dbus_error_free", null, P),
        threads_init_default = fn("dbus_threads_init_default", I),
        bus_get_private = fn("dbus_bus_get_private", P, I, P),
        set_exit_on_disconnect = fn("dbus_connection_set_exit_on_disconnect", null, P, I),
        bus_get_unique_name = fn("dbus_bus_get_unique_name", P, P),
        bus_request_name = fn("dbus_bus_request_name", I, P, P, I, P),
        bus_name_has_owner = fn("dbus_bus_name_has_owner", I, P, P, P),
        bus_add_match = fn("dbus_bus_add_match", null, P, P, P),
        add_filter = fn("dbus_connection_add_filter", I, P, P, P, P),
        read_write_dispatch = fn("dbus_connection_read_write_dispatch", I, P, I),
        send = fn("dbus_connection_send", I, P, P, P),
        send_with_reply_and_block = fn("dbus_connection_send_with_reply_and_block", P, P, P, I, P),
        flush = fn("dbus_connection_flush", null, P),
        close = fn("dbus_connection_close", null, P),
        connection_unref = fn("dbus_connection_unref", null, P),
        message_get_type = fn("dbus_message_get_type", I, P),
        message_get_interface = fn("dbus_message_get_interface", P, P),
        message_get_member = fn("dbus_message_get_member", P, P),
        message_get_path = fn("dbus_message_get_path", P, P),
        new_method_return = fn("dbus_message_new_method_return", P, P),
        new_error = fn("dbus_message_new_error", P, P, P, P),
        new_method_call = fn("dbus_message_new_method_call", P, P, P, P, P),
        new_signal = fn("dbus_message_new_signal", P, P, P, P),
        message_unref = fn("dbus_message_unref", null, P),
        iter_init = fn("dbus_message_iter_init", I, P, P),
        iter_get_arg_type = fn("dbus_message_iter_get_arg_type", I, P),
        iter_get_basic = fn("dbus_message_iter_get_basic", null, P, P),
        iter_next = fn("dbus_message_iter_next", I, P),
        iter_recurse = fn("dbus_message_iter_recurse", null, P, P),
        iter_get_fixed_array = fn("dbus_message_iter_get_fixed_array", null, P, P, P),
        iter_init_append = fn("dbus_message_iter_init_append", null, P, P),
        iter_append_basic = fn("dbus_message_iter_append_basic", I, P, I, P),
        iter_append_fixed_array = fn("dbus_message_iter_append_fixed_array", I, P, I, P, I),
        iter_open_container = fn("dbus_message_iter_open_container", I, P, I, P, P),
        iter_close_container = fn("dbus_message_iter_close_container", I, P, P);

    static MethodHandle fn(String name, MemoryLayout result, MemoryLayout... args) {
        var d = result == null ? FunctionDescriptor.ofVoid(args) : FunctionDescriptor.of(result, args);
        return LINKER.downcallHandle(LIB.findOrThrow(name), d);
    }

    static String string(MemorySegment p) { return p.equals(NULL) ? null : p.reinterpret(Long.MAX_VALUE).getString(0); }

    static RuntimeException fail(Throwable t) {
        if (t instanceof Error e) throw e;
        return t instanceof RuntimeException r ? r : new IllegalStateException(t);
    }

    private DBus() {}
}
