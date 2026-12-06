package littlejlib.fxtray.win;

/// A piece of work for the tray thread; it may call Win32 and throw.
@FunctionalInterface
interface Task {
    void run() throws Throwable;
}
