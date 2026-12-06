package littlejlib.fxtray;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import javafx.geometry.Rectangle2D;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.image.WritableImage;
import javafx.stage.Screen;
import littlejlib.fxtray.win.Edge;
import org.junit.jupiter.api.Test;

import static littlejlib.fxtray.FxTray.item;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// The first open after the warm-up once measured the menu while its window was hidden, when the
/// scene has let go of its stylesheets: JavaFX logged "Could not resolve '-fx-text-background-color'"
/// for every label (seen in a real run, 2026-12-07). Nothing may be logged on javafx.css now.
class TrayMenuCssTest {

    @Test void openingAfterTheWarmUpLogsNoCssLookupFailure() throws Exception {
        var logged = new ArrayList<String>();
        var css = Logger.getLogger("javafx.css");
        var handler = new Handler() {
            @Override public void publish(LogRecord r) { logged.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        };
        css.addHandler(handler);
        try {
            var tray = FxTray.of("css").icon(new WritableImage(16, 16))
                .items(() -> List.of(item("One", () -> {}), new SeparatorMenuItem(), item("Two", () -> {})));
            tray.backend = new FakeBackend();
            Fx.run(() -> { tray.menu = new TrayMenu(tray); tray.menu.prewarm(); });
            Fx.settle();
            Thread.sleep(300);
            Fx.run(() -> {
                var work = Screen.getPrimary().getVisualBounds();
                tray.menu.show(new Rectangle2D(work.getMinX(), work.getMaxY() - 30, 24, 24), Edge.LEFT, work, false);
            });
            Fx.settle();
        } finally {
            css.removeHandler(handler);
        }
        assertEquals(List.of(), logged.stream().filter(m -> m != null && m.contains("Could not resolve")).toList());
    }
}
