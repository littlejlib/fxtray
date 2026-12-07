package littlejlib.fxtray;

import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;

/// A screen point as the rectangle the menu is placed against, and the work area around it, for
/// backends that know only where the pointer was (no taskbar edge).
final class Screens {

    static Rectangle2D point(double x, double y) { return new Rectangle2D(x, y, 1, 1); }

    static Rectangle2D work(double x, double y) {
        var s = Screen.getScreensForRectangle(x, y, 1, 1);
        return (s.isEmpty() ? Screen.getPrimary() : s.getFirst()).getVisualBounds();
    }

    private Screens() {}
}
