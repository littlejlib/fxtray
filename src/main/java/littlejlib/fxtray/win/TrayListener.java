package littlejlib.fxtray.win;

/// What the user did to the icon, called on the tray's own thread: hand anything slow, and
/// anything that touches JavaFX, to another thread.
public interface TrayListener {

    /// A left click (NIN_SELECT).
    void click(Anchor at);

    /// A right click, the menu key or Shift+F10 (WM_CONTEXTMENU), or Enter or Space on the icon
    /// after Win+B (NIN_KEYSELECT, which Windows sends twice and the tray passes on once).
    void menu(Anchor at, boolean keyboard);

    /// The balloon was clicked, or went away unclicked.
    void balloon(boolean clicked);

    /// The icon size or the taskbar's light/dark changed (DPI, display or theme): draw again.
    void restyle(int size, boolean lightTaskbar);
}
