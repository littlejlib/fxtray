package littlejlib.fxtray;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BaseMultiResolutionImage;
import java.awt.image.BufferedImage;
import java.util.stream.IntStream;

import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import javafx.stage.Stage;
import littlejlib.fxtray.win.Edge;

/// The java.awt fallback, for macOS and Linux only until their FFM backends pass their tests:
/// AWT's icon, the same JavaFX menu at the cursor. FxTray loads it by name, so Windows never loads
/// AWT. AWT cannot tell a balloon click from a double click, has no quiet balloon, and no keyboard
/// opening; those work on Windows only.
final class AwtBackend implements Backend {

    static final int[] SIZES = { 16, 20, 22, 24, 32, 40, 44, 48, 64 };

    final FxTray tray;
    TrayIcon icon;

    AwtBackend(FxTray tray) { this.tray = tray; }

    @Override public boolean install() {
        if (!SystemTray.isSupported()) return false;
        icon = new TrayIcon(picture(), tray.tooltipText());
        icon.setImageAutoSize(true);
        icon.addMouseListener(new MouseAdapter() {
            @Override public void mouseReleased(MouseEvent e) {
                var x = (double) e.getXOnScreen();
                var y = (double) e.getYOnScreen();
                if (e.getButton() == MouseEvent.BUTTON1) Platform.runLater(() -> tray.clicked(point(x, y), Edge.UNKNOWN, work(x, y)));
                else if (e.getButton() == MouseEvent.BUTTON3 || e.isPopupTrigger()) Platform.runLater(() -> tray.menuAt(point(x, y), Edge.UNKNOWN, work(x, y), false));
            }
        });
        try {
            EventQueue.invokeAndWait(() -> { try { SystemTray.getSystemTray().add(icon); } catch (AWTException e) { throw new IllegalStateException(e); } });
            return true;
        } catch (Exception e) { return false; }
    }

    @Override public void redraw() { var p = picture(); EventQueue.invokeLater(() -> icon.setImage(p)); }

    @Override public void tooltip(String text) { EventQueue.invokeLater(() -> icon.setToolTip(text)); }

    @Override public void balloon(String title, String text, boolean quiet) {
        EventQueue.invokeLater(() -> icon.displayMessage(title, text, TrayIcon.MessageType.NONE));
    }

    @Override public void remove() { var i = icon; EventQueue.invokeLater(() -> SystemTray.getSystemTray().remove(i)); }

    @Override public void front(Stage menu) {}

    @Override public void focusTray() {}

    @Override public boolean enterHeld() { return false; }

    /// Every size the platform might ask for, each drawn by the app at that size.
    Image picture() {
        return new BaseMultiResolutionImage(IntStream.of(SIZES).mapToObj(s -> (Image) buffered(s)).toArray(Image[]::new));
    }

    BufferedImage buffered(int size) {
        var px = FxImages.argb(tray.drawer.draw(size, Theme.LIGHT), size);
        var out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        out.setRGB(0, 0, size, size, px, 0, size);
        return out;
    }

    static Rectangle2D point(double x, double y) { return new Rectangle2D(x, y, 1, 1); }

    static Rectangle2D work(double x, double y) {
        var s = Screen.getScreensForRectangle(x, y, 1, 1);
        return (s.isEmpty() ? Screen.getPrimary() : s.getFirst()).getVisualBounds();
    }
}
