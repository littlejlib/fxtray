package littlejlib.fxtray.win;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.nio.charset.StandardCharsets;

import static java.lang.foreign.ValueLayout.*;

/// The Win32 calls of the tray, as downcall handles. Loaded only on Windows. Each distinct
/// signature is also a line of the native-image metadata in META-INF.
final class Win32 {

    static final Linker LINKER = Linker.nativeLinker();
    static final MemorySegment NULL = MemorySegment.NULL;
    static final SymbolLookup
        USER32 = lib("user32"),
        KERNEL32 = lib("kernel32"),
        SHELL32 = lib("shell32"),
        SHCORE = lib("shcore"),
        GDI32 = lib("gdi32"),
        ADVAPI32 = lib("advapi32");

    static final AddressLayout P = ADDRESS;
    static final ValueLayout.OfInt I = JAVA_INT;
    static final ValueLayout.OfLong L = JAVA_LONG;

    static final MethodHandle
        GetModuleHandleW = fn(KERNEL32, "GetModuleHandleW", P, P),
        GetCurrentThreadId = fn(KERNEL32, "GetCurrentThreadId", I),
        GetCurrentProcessId = fn(KERNEL32, "GetCurrentProcessId", I),
        RegisterClassExW = fn(USER32, "RegisterClassExW", JAVA_SHORT, P),
        UnregisterClassW = fn(USER32, "UnregisterClassW", I, P, P),
        CreateWindowExW = fn(USER32, "CreateWindowExW", P, I, P, P, I, I, I, I, I, P, P, P, P),
        DefWindowProcW = fn(USER32, "DefWindowProcW", L, P, I, L, L),
        GetMessageW = fn(USER32, "GetMessageW", I, P, P, I, I),
        TranslateMessage = fn(USER32, "TranslateMessage", I, P),
        DispatchMessageW = fn(USER32, "DispatchMessageW", L, P),
        PostMessageW = fn(USER32, "PostMessageW", I, P, I, L, L),
        PostQuitMessage = fn(USER32, "PostQuitMessage", null, I),
        DestroyWindow = fn(USER32, "DestroyWindow", I, P),
        RegisterWindowMessageW = fn(USER32, "RegisterWindowMessageW", I, P),
        SetThreadDpiAwarenessContext = fn(USER32, "SetThreadDpiAwarenessContext", P, P),
        GetSystemMetricsForDpi = fn(USER32, "GetSystemMetricsForDpi", I, I, I),
        GetDpiForWindow = fn(USER32, "GetDpiForWindow", I, P),
        FindWindowW = fn(USER32, "FindWindowW", P, P, P),
        FindWindowExW = fn(USER32, "FindWindowExW", P, P, P, P, P),
        GetWindowThreadProcessId = fn(USER32, "GetWindowThreadProcessId", I, P, P),
        GetForegroundWindow = fn(USER32, "GetForegroundWindow", P),
        AttachThreadInput = fn(USER32, "AttachThreadInput", I, I, I, I),
        SetForegroundWindow = fn(USER32, "SetForegroundWindow", I, P),
        BringWindowToTop = fn(USER32, "BringWindowToTop", I, P),
        SwitchToThisWindow = fn(USER32, "SwitchToThisWindow", null, P, I),
        GetAsyncKeyState = fn(USER32, "GetAsyncKeyState", JAVA_SHORT, I),
        MonitorFromRect = fn(USER32, "MonitorFromRect", P, P, I),
        GetMonitorInfoW = fn(USER32, "GetMonitorInfoW", I, P, P),
        CreateIconIndirect = fn(USER32, "CreateIconIndirect", P, P),
        CreateIconFromResourceEx = fn(USER32, "CreateIconFromResourceEx", P, P, I, I, I, I, I, I),
        DestroyIcon = fn(USER32, "DestroyIcon", I, P),
        Shell_NotifyIconW = fn(SHELL32, "Shell_NotifyIconW", I, I, P),
        Shell_NotifyIconGetRect = fn(SHELL32, "Shell_NotifyIconGetRect", I, P, P),
        SHAppBarMessage = fn(SHELL32, "SHAppBarMessage", L, I, P),
        ShellExecuteW = fn(SHELL32, "ShellExecuteW", P, P, P, P, P, P, I),
        GetDpiForMonitor = fn(SHCORE, "GetDpiForMonitor", I, P, I, P, P),
        CreateDIBSection = fn(GDI32, "CreateDIBSection", P, P, P, I, P, P, I),
        CreateBitmap = fn(GDI32, "CreateBitmap", P, I, I, I, I, P),
        DeleteObject = fn(GDI32, "DeleteObject", I, P),
        RegGetValueW = fn(ADVAPI32, "RegGetValueW", I, P, P, P, I, P, P, P);

    static SymbolLookup lib(String name) { return SymbolLookup.libraryLookup(name, Arena.global()); }

    static MethodHandle fn(SymbolLookup lib, String name, MemoryLayout result, MemoryLayout... args) {
        var d = result == null ? FunctionDescriptor.ofVoid(args) : FunctionDescriptor.of(result, args);
        return LINKER.downcallHandle(lib.findOrThrow(name), d);
    }

    static MemorySegment wide(Arena a, String s) { return a.allocateFrom(s, StandardCharsets.UTF_16LE); }

    static MemorySegment handle(long address) { return MemorySegment.ofAddress(address); }

    static RuntimeException fail(Throwable t) {
        if (t instanceof Error e) throw e;
        return t instanceof RuntimeException r ? r : new IllegalStateException(t);
    }

    private Win32() {}
}
