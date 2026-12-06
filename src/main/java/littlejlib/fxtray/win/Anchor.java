package littlejlib.fxtray.win;

import java.util.Objects;

/// Where a tray event happened, in physical pixels: the icon's rectangle (in the overflow when it
/// is there), the taskbar's edge, and the monitor with its work area and DPI. Read by the tray
/// thread when the event arrives, while Windows still shows what the user acted on.
public record Anchor(Rect icon, Edge edge, Rect monitor, Rect work, int dpi) {

    public Anchor {
        Objects.requireNonNull(icon);
        Objects.requireNonNull(edge);
        Objects.requireNonNull(monitor);
        Objects.requireNonNull(work);
        if (dpi <= 0) dpi = 96;
    }

    public double scale() { return dpi / 96.0; }
}
