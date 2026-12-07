package littlejlib.fxtray.mac;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;

import static java.lang.foreign.ValueLayout.*;

/// The Objective-C runtime through FFM, enough for a status item: classes, selectors, a class made
/// at run time, and objc_msgSend bound once per call shape. Loaded only on macOS. A struct return
/// goes through objc_msgSend_stret on x86_64 and through objc_msgSend on arm64, as the ABI wants.
final class Objc {

    static final Linker LINKER = Linker.nativeLinker();
    static final MemorySegment NULL = MemorySegment.NULL;
    static final SymbolLookup
        OBJC = SymbolLookup.libraryLookup("/usr/lib/libobjc.A.dylib", Arena.global()),
        APPKIT = SymbolLookup.libraryLookup("/System/Library/Frameworks/AppKit.framework/AppKit", Arena.global());
    static final AddressLayout P = ADDRESS;
    static final StructLayout
        SIZE = MemoryLayout.structLayout(JAVA_DOUBLE.withName("w"), JAVA_DOUBLE.withName("h")),
        RECT = MemoryLayout.structLayout(JAVA_DOUBLE.withName("x"), JAVA_DOUBLE.withName("y"), JAVA_DOUBLE.withName("w"), JAVA_DOUBLE.withName("h"));
    static final boolean ARM = System.getProperty("os.arch", "").contains("aarch64") || System.getProperty("os.arch", "").contains("arm64");

    static final MethodHandle
        getClass = fn(OBJC, "objc_getClass", P, P),
        selector = fn(OBJC, "sel_registerName", P, P),
        allocateClassPair = fn(OBJC, "objc_allocateClassPair", P, P, P, JAVA_LONG),
        addMethod = fn(OBJC, "class_addMethod", JAVA_BYTE, P, P, P, P),
        registerClassPair = fn(OBJC, "objc_registerClassPair", null, P),
        send = msg(P, P, P),
        sendId = msg(P, P, P, P),
        sendDouble = msg(P, P, P, JAVA_DOUBLE),
        sendBytes = msg(P, P, P, P, JAVA_LONG),
        sendLong = msg(JAVA_LONG, P, P),
        sendVoid = msg(null, P, P),
        sendVoidId = msg(null, P, P, P),
        sendLongArg = msg(JAVA_LONG, P, P, JAVA_LONG),
        sendVoidBool = msg(null, P, P, JAVA_BYTE),
        sendVoidSize = msg(null, P, P, SIZE),
        sendRect = LINKER.downcallHandle(OBJC.findOrThrow(ARM ? "objc_msgSend" : "objc_msgSend_stret"), FunctionDescriptor.of(RECT, P, P));

    static MethodHandle fn(SymbolLookup lib, String name, MemoryLayout result, MemoryLayout... args) {
        var d = result == null ? FunctionDescriptor.ofVoid(args) : FunctionDescriptor.of(result, args);
        return LINKER.downcallHandle(lib.findOrThrow(name), d);
    }

    static MethodHandle msg(MemoryLayout result, MemoryLayout... args) { return fn(OBJC, "objc_msgSend", result, args); }

    static MemorySegment cls(String name) {
        try (var a = Arena.ofConfined()) { return (MemorySegment) getClass.invokeExact(a.allocateFrom(name)); }
        catch (Throwable t) { throw fail(t); }
    }

    static MemorySegment sel(String name) {
        try (var a = Arena.ofConfined()) { return (MemorySegment) selector.invokeExact(a.allocateFrom(name)); }
        catch (Throwable t) { throw fail(t); }
    }

    static MemorySegment call(MemorySegment target, String selector) throws Throwable { return (MemorySegment) send.invokeExact(target, sel(selector)); }

    static MemorySegment call(MemorySegment target, String selector, MemorySegment arg) throws Throwable { return (MemorySegment) sendId.invokeExact(target, sel(selector), arg); }

    static void tell(MemorySegment target, String selector, MemorySegment arg) throws Throwable { sendVoidId.invokeExact(target, sel(selector), arg); }

    static void tell(MemorySegment target, String selector) throws Throwable { sendVoid.invokeExact(target, sel(selector)); }

    /// An autoreleased NSString.
    static MemorySegment string(String s) throws Throwable {
        try (var a = Arena.ofConfined()) { return call(cls("NSString"), "stringWithUTF8String:", a.allocateFrom(s == null ? "" : s)); }
    }

    static String text(MemorySegment nsString) throws Throwable {
        if (nsString.equals(NULL)) return null;
        var utf8 = call(nsString, "UTF8String");
        return utf8.equals(NULL) ? null : utf8.reinterpret(Long.MAX_VALUE).getString(0);
    }

    static RuntimeException fail(Throwable t) {
        if (t instanceof Error e) throw e;
        return t instanceof RuntimeException r ? r : new IllegalStateException(t);
    }

    private Objc() {}
}
