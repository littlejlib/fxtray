package littlejlib.fxtray.linux;

/// What the panel asked of the icon, called on the item's own thread: hand anything that touches
/// JavaFX to the JavaFX thread. Coordinates are the panel's, in screen pixels; 0, 0 when it gives none.
public interface SniListener {

    /// A left click (Activate).
    void activate(int x, int y);

    /// A right click or the panel's menu key (ContextMenu, or SecondaryActivate on panels that send it).
    void menu(int x, int y);

    /// The notification shown last was clicked.
    default void notificationClicked() {}
}
