package littlejlib.fxtray;

import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import littlejlib.fxtray.win.Edge;

/// Where the menu's card goes: beside the taskbar, against the icon, on whichever edge the taskbar
/// is, inside the work area. With no edge (the java.awt fallback gives only the cursor), the card's
/// bottom-right corner goes at the point, or its top-right when there is no room above.
/// All in the JavaFX units of one screen; pure, so PlacementTest covers every edge.
final class Placement {

    static final double GAP = 6;

    static Point2D card(Rectangle2D icon, Edge edge, Rectangle2D work, double w, double h) {
        var cx = icon.getMinX() + icon.getWidth() / 2;
        var cy = icon.getMinY() + icon.getHeight() / 2;
        var acrossX = clamp(cx - w / 2, work.getMinX() + GAP, work.getMaxX() - w - GAP);
        var acrossY = clamp(cy - h / 2, work.getMinY() + GAP, work.getMaxY() - h - GAP);
        return switch (edge) {
            case BOTTOM -> new Point2D(acrossX, work.getMaxY() - h - GAP);
            case TOP -> new Point2D(acrossX, work.getMinY() + GAP);
            case LEFT -> new Point2D(work.getMinX() + GAP, acrossY);
            case RIGHT -> new Point2D(work.getMaxX() - w - GAP, acrossY);
            case UNKNOWN -> {
                var y = icon.getMinY() - h < work.getMinY() ? icon.getMaxY() : icon.getMinY() - h;
                yield new Point2D(clamp(icon.getMaxX() - w, work.getMinX(), work.getMaxX() - w), clamp(y, work.getMinY(), work.getMaxY() - h));
            }
        };
    }

    static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(v, Math.max(lo, hi))); }

    private Placement() {}
}
