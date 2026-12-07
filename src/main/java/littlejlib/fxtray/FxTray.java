package littlejlib.fxtray;

import java.util.List;
import java.util.function.Supplier;

import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.MenuItem;
import javafx.scene.image.Image;
import littlejlib.fxtray.linux.Sni;
import littlejlib.fxtray.win.Edge;

/// A system tray icon whose menu is drawn by JavaFX, through FFM and with no java.awt: on Windows
/// Shell_NotifyIcon, on Linux a StatusNotifierItem over D-Bus. On macOS, for now, java.awt's icon
/// with the same JavaFX menu.
///
///     var tray = FxTray.of("myapp")
///         .icon((size, theme) -> Icons.draw(size, theme))
///         .tooltip(() -> "myapp: 3 jobs")
///         .status(() -> "3 jobs running")
///         .items(() -> List.of(item("Open myapp", this::show), new SeparatorMenuItem(), item("Exit", this::exit)))
///         .onClick(this::show);
///     tray.install();
///
/// The menu: Up and Down move, Enter or F2 runs, Esc closes; no letter or digit ever acts. A left
/// click runs `onClick` (or opens the menu when there is none); a right click, the menu key, or
/// Win+B then Enter on the icon opens the menu.
public final class FxTray {

    final String name;
    IconDrawer drawer;
    String color = "#2e6da8";
    Supplier<String> tooltip, status;
    Supplier<List<MenuItem>> items = List::of;
    Runnable onClick, onBalloonClick;
    boolean enterRuns = true;
    Backend backend;
    TrayMenu menu;

    FxTray(String name) { this.name = name; }

    /// `name` heads the menu and is the tooltip when there is no other.
    public static FxTray of(String name) { return new FxTray(name); }

    /// The icon, drawn at the exact pixel size the tray wants, for the taskbar's theme.
    public FxTray icon(IconDrawer drawer) { this.drawer = drawer; return this; }

    /// One picture for every size and theme, scaled down as needed.
    public FxTray icon(Image picture) { return icon((size, theme) -> picture); }

    /// The menu header's colour, CSS form (#2e6da8).
    public FxTray color(String css) { color = css; return this; }

    public FxTray tooltip(Supplier<String> text) { tooltip = text; return this; }

    /// The line under the name in the menu's header; asked each time the menu opens.
    public FxTray status(Supplier<String> line) { status = line; return this; }

    /// The menu's rows: MenuItems (text, disabled, onAction) and SeparatorMenuItems, asked afresh each time it opens.
    public FxTray items(Supplier<List<MenuItem>> rows) { items = rows; return this; }

    public FxTray onClick(Runnable action) { onClick = action; return this; }

    /// False: only F2 runs a row, for an app whose menu must never act on a stray Enter.
    public FxTray enterRuns(boolean on) { enterRuns = on; return this; }

    /// A row that runs `action`, the common case of `items`.
    public static MenuItem item(String text, Runnable action) {
        var m = new MenuItem(text);
        m.setMnemonicParsing(false);
        m.setOnAction(e -> action.run());
        return m;
    }

    /// Puts the icon in the tray, on the JavaFX thread. False when this desktop has no tray, which is
    /// never a reason to stop the app. Turns JavaFX's implicit exit off: with a tray, closing the last
    /// window must not end the app (quit with `remove()` and `Platform.exit()`).
    public boolean install() {
        if (!Platform.isFxApplicationThread()) throw new IllegalStateException("FxTray.install() runs on the JavaFX thread");
        if (drawer == null) throw new IllegalStateException("FxTray needs an icon");
        Platform.setImplicitExit(false);
        var b = platform();
        if (b == null || !b.install()) return false;
        backend = b;
        menu = new TrayMenu(this);
        menu.prewarm();
        return true;
    }

    /// Draws the icon and sets the tooltip again, e.g. after the app's state changed. Any thread.
    public void refresh() {
        fx(() -> {
            if (backend == null) return;
            backend.redraw();
            backend.tooltip(tooltipText());
        });
    }

    /// A notification from the icon; `onClick` (may be null) runs when the user clicks it.
    /// `quiet`: no sound from Windows, for an app that plays its own. Any thread.
    public void balloon(String title, String text, boolean quiet, Runnable onClick) {
        fx(() -> {
            onBalloonClick = onClick;
            if (backend != null) backend.balloon(title, text, quiet);
        });
    }

    /// Takes the icon away. Any thread.
    public void remove() {
        fx(() -> {
            if (menu != null) menu.close();
            if (backend != null) backend.remove();
            backend = null;
        });
    }

    public boolean isInstalled() { return backend != null; }

    String tooltipText() { return tooltip == null ? name : tooltip.get(); }

    Image headerIcon() { return drawer.draw(64, Theme.LIGHT); }

    void clicked(Rectangle2D icon, Edge edge, Rectangle2D work) {
        if (onClick != null) onClick.run();
        else if (menu != null) menu.toggle(icon, edge, work, false);
    }

    void menuAt(Rectangle2D icon, Edge edge, Rectangle2D work, boolean keyboard) {
        if (menu != null) menu.toggle(icon, edge, work, keyboard);
    }

    void balloonEnded(boolean clicked) { if (clicked && onBalloonClick != null) onBalloonClick.run(); }

    static boolean windows() { return System.getProperty("os.name", "").startsWith("Windows"); }

    /// Windows: Shell_NotifyIcon. Linux: a StatusNotifierItem when a watcher is on the session bus.
    /// macOS: an NSStatusItem with -Dlittlejlib.fxtray.mac=native, until it has passed its tests.
    /// Otherwise (macOS for now, or an old X11 tray) the java.awt fallback.
    Backend platform() {
        if (windows()) return new WinBackend(this);
        var os = System.getProperty("os.name", "");
        if (os.startsWith("Linux") && Sni.available()) return new LinuxBackend(this);
        if (os.startsWith("Mac") && "native".equals(System.getProperty("littlejlib.fxtray.mac"))) return new MacBackend(this);
        return awt();
    }

    /// By name, so that the JVM never loads a java.awt class where it is not needed.
    Backend awt() {
        try { return (Backend) Class.forName("littlejlib.fxtray.AwtBackend").getDeclaredConstructor(FxTray.class).newInstance(this); }
        catch (ReflectiveOperationException | LinkageError e) { return null; }
    }

    static void fx(Runnable r) { if (Platform.isFxApplicationThread()) r.run(); else Platform.runLater(r); }
}
