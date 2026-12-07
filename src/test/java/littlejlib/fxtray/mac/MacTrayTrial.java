package littlejlib.fxtray.mac;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import javafx.application.Platform;
import javafx.scene.image.WritableImage;
import javafx.stage.Screen;
import littlejlib.fxtray.FxTray;
import littlejlib.fxtray.Png;

import static littlejlib.fxtray.mac.Objc.*;

/// The status item on a real macOS menu bar (CI's macOS runner): JavaFX's own toolkit, not headless,
/// because AppKit must be called on its main thread, which is JavaFX's thread on macOS. Checks the item,
/// clicks it with performClick, and saves a screenshot of the menu bar's right end to the path given.
/// Prints PASS or FAIL per check; the exit code is the number of failures.
public final class MacTrayTrial {

    static int failures;
    static final List<String> heard = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        var shot = args.length > 0 ? args[0] : "menubar.png";
        var up = new CountDownLatch(1);
        var tray = new MacTray(new MacListener() {
            @Override public void click(double x, double y, double w, double h) { heard.add("click " + (int) x + "," + (int) y + " " + (int) w + "x" + (int) h); }
            @Override public void menu(double x, double y, double w, double h) { heard.add("menu"); }
        });
        Platform.startup(() -> {});
        Platform.setImplicitExit(false);
        Platform.runLater(() -> {
            try {
                check("the Objective-C runtime answers", !cls("NSStatusBar").equals(NULL));
                check("start", tray.start(disc(36), 18, "fxtray trial"));
                check("the item has a button", !tray.button.equals(NULL));
                check("tooltip reads back", "fxtray trial".equals(text(call(tray.button, "toolTip"))));
                check("the button has the image", !call(tray.button, "image").equals(NULL));
                System.out.println("menu bar dark: " + MacTray.darkMenuBar());
                var fx = FxTray.of("fxtray trial 2").icon(new WritableImage(36, 36));
                check("FxTray.install() goes through the native backend", fx.install());
                fx.remove();
            } catch (Throwable t) { t.printStackTrace(); check("no exception", false); }
            up.countDown();
        });
        up.await(30, TimeUnit.SECONDS);
        Thread.sleep(1500);
        var clicked = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                var f = tray.frame();
                System.out.println("frame " + (f == null ? "none" : (int) f[0] + "," + (int) f[1] + " " + (int) f[2] + "x" + (int) f[3]));
                check("the bar placed the button", f != null && f[2] > 0 && f[1] >= 0 && f[1] < 60);
                tell(tray.button, "performClick:", NULL);
                check("performClick reached the listener as a click", !heard.isEmpty() && heard.getFirst().startsWith("click"));
            } catch (Throwable t) { t.printStackTrace(); check("no exception", false); }
            clicked.countDown();
        });
        clicked.await(30, TimeUnit.SECONDS);
        var width = (int) Screen.getPrimary().getBounds().getWidth();
        var p = new ProcessBuilder("screencapture", "-x", "-R" + Math.max(0, width - 700) + ",0,700,40", shot).inheritIO().start();
        System.out.println("screenshot " + shot + ": exit " + p.waitFor());
        var gone = new CountDownLatch(1);
        Platform.runLater(() -> { tray.remove(); check("removed", tray.item.equals(NULL)); gone.countDown(); });
        gone.await(30, TimeUnit.SECONDS);
        System.out.println(failures == 0 ? "ALL PASSED" : failures + " FAILED");
        Platform.exit();
        System.exit(failures);
    }

    /// A blue disc with a white ring, size x size pixels, as PNG.
    static byte[] disc(int size) {
        var px = new int[size * size];
        var c = (size - 1) / 2.0;
        for (var y = 0; y < size; y++) for (var x = 0; x < size; x++) {
            var d = Math.hypot(x - c, y - c);
            px[y * size + x] = d <= c ? (d > c - 3 ? 0xFFFFFFFF : 0xFF2E6DA8) : 0;
        }
        return Png.encode(px, size, size);
    }

    static void check(String what, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + what);
        if (!ok) failures++;
    }
}
