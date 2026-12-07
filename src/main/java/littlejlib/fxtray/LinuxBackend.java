package littlejlib.fxtray;

import java.util.List;
import java.util.stream.IntStream;

import javafx.application.Platform;
import javafx.stage.Stage;
import littlejlib.fxtray.linux.Pixmap;
import littlejlib.fxtray.linux.Sni;
import littlejlib.fxtray.linux.SniListener;
import littlejlib.fxtray.win.Edge;

import static littlejlib.fxtray.Screens.*;

/// FxTray on Linux: a StatusNotifierItem over D-Bus (KDE, XFCE, waybar, GNOME with the AppIndicator
/// extension), no java.awt. The panel picks the size it wants from several; balloons are desktop
/// notifications. Panels mostly have a dark bar, so the icon is drawn for a DARK taskbar.
final class LinuxBackend implements Backend, SniListener {

    static final int[] SIZES = { 16, 22, 24, 32, 48 };

    final FxTray tray;
    final Sni item;

    LinuxBackend(FxTray tray) {
        this.tray = tray;
        item = new Sni(tray.name, this);
    }

    @Override public boolean install() { return item.start(pixmaps(), tray.tooltipText()); }

    @Override public void redraw() { item.icon(pixmaps()); }

    @Override public void tooltip(String text) { item.tooltip(text); }

    @Override public void balloon(String title, String text, boolean quiet) { item.notification(title, text, quiet); }

    @Override public void remove() { item.remove(); }

    @Override public void front(Stage menu) {}

    @Override public void focusTray() {}

    @Override public boolean enterHeld() { return false; }

    @Override public void activate(int x, int y) { Platform.runLater(() -> tray.clicked(point(x, y), Edge.UNKNOWN, work(x, y))); }

    @Override public void menu(int x, int y) { Platform.runLater(() -> tray.menuAt(point(x, y), Edge.UNKNOWN, work(x, y), false)); }

    @Override public void notificationClicked() { Platform.runLater(() -> tray.balloonEnded(true)); }

    List<Pixmap> pixmaps() {
        return IntStream.of(SIZES).mapToObj(s -> new Pixmap(s, FxImages.argb(tray.drawer.draw(s, Theme.DARK), s))).toList();
    }
}
