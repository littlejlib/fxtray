package littlejlib.fxtray.mac;

/// What the user did to the status item, called on the main thread (JavaFX's thread on macOS).
/// The rectangle is the item's button in screen points, top-left origin like JavaFX's.
public interface MacListener {

    /// A left click.
    void click(double x, double y, double w, double h);

    /// A right click or a control-click.
    void menu(double x, double y, double w, double h);
}
