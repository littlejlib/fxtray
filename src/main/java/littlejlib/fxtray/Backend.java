package littlejlib.fxtray;

import javafx.stage.Stage;

/// One platform's tray icon under FxTray. Every method runs on the JavaFX thread; the backend calls
/// FxTray back on the JavaFX thread too.
interface Backend {

    /// Puts the icon up; false when this desktop has no tray.
    boolean install();

    /// Draws the icon again at the current size and theme and shows it.
    void redraw();

    void tooltip(String text);

    void balloon(String title, String text, boolean quiet);

    void remove();

    /// Makes the menu's window the one the keyboard types into, after it is shown.
    void front(Stage menu);

    /// Gives the keyboard back to the notification area (Esc in a menu opened from the keyboard).
    void focusTray();

    /// Whether Enter is held down right now (still down from the keystroke that opened the menu).
    boolean enterHeld();
}
