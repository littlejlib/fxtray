package littlejlib.fxtray.linux;

/// A call that may throw anything, for Panel.fails.
@FunctionalInterface
interface Attempt {
    Object run() throws Throwable;
}
