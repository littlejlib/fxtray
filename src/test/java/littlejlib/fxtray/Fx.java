package littlejlib.fxtray;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import javafx.application.Platform;

/// The JavaFX toolkit for tests: started once (headless, from the pom), code run on its thread.
final class Fx {

    static boolean started;

    /// The headless platform cannot paint a window far off its screen (HeadlessWindow.blit throws), and
    /// the menu's hidden owner sits at -32000 by design; that one trace is dropped, every other is printed.
    static synchronized void start() {
        if (started) return;
        Platform.startup(() -> {});
        Platform.setImplicitExit(false);
        Platform.runLater(() -> {
            var fx = Thread.currentThread();
            var usual = fx.getUncaughtExceptionHandler();
            fx.setUncaughtExceptionHandler((t, e) -> {
                var offScreen = e instanceof IndexOutOfBoundsException && java.util.Arrays.stream(e.getStackTrace()).anyMatch(f -> f.toString().contains("HeadlessWindow.blit"));
                if (!offScreen) usual.uncaughtException(t, e);
            });
        });
        started = true;
    }

    static <T> T on(Callable<T> work) {
        start();
        var f = new CompletableFuture<T>();
        Platform.runLater(() -> {
            try { f.complete(work.call()); } catch (Throwable t) { f.completeExceptionally(t); }
        });
        try { return f.get(20, TimeUnit.SECONDS); }
        catch (Exception e) { throw new IllegalStateException(e.getCause() == null ? e : e.getCause()); }
    }

    static void run(Runnable work) { on(() -> { work.run(); return null; }); }

    /// Lets the work already queued on the JavaFX thread (Platform.runLater) finish.
    static void settle() { run(() -> {}); run(() -> {}); }

    private Fx() {}
}
