package littlejlib.fxtray;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;
import javafx.stage.Screen;
import javafx.stage.Stage;
import littlejlib.fxtray.win.*;

/// FxTray on Windows: NativeTray through FFM, no java.awt. Icons are made at the exact tray size and
/// kept by image and size, so animation frames are made once; the shown one is never destroyed.
final class WinBackend implements Backend, TrayListener {

    static final int KEEP = 64, VK_RETURN = 0x0D;

    final FxTray tray;
    final NativeTray icon = new NativeTray(this);
    final Map<Key, NativeIcon> made = new LinkedHashMap<>(16, 0.75f, true);
    NativeIcon shown;
    int size;
    Theme theme;

    WinBackend(FxTray tray) { this.tray = tray; }

    @Override public boolean install() {
        size = Geometry.iconSize();
        theme = Geometry.lightTaskbar() ? Theme.LIGHT : Theme.DARK;
        shown = icon(tray.drawer.draw(size, theme), size);
        return icon.start(shown, tray.tooltipText());
    }

    @Override public void redraw() {
        var next = icon(tray.drawer.draw(size, theme), size);
        if (next != shown) { shown = next; icon.icon(next); }
        trim();
    }

    @Override public void tooltip(String text) { icon.tooltip(text); }

    @Override public void balloon(String title, String text, boolean quiet) {
        var big = Geometry.largeIconSize();
        icon.balloon(title, text, quiet, icon(tray.drawer.draw(big, Theme.LIGHT), big));
    }

    @Override public void remove() {
        icon.remove();
        made.values().forEach(NativeIcon::close);
        made.clear();
    }

    @Override public void front(Stage menu) { Foreground.bring(Foreground.window(menu.getTitle())); }

    @Override public void focusTray() { icon.focus(); }

    @Override public boolean enterHeld() { return Foreground.keyDown(VK_RETURN); }

    @Override public void click(Anchor at) { Platform.runLater(() -> tray.clicked(fx(at.icon(), at), at.edge(), fx(at.work(), at))); }

    @Override public void menu(Anchor at, boolean keyboard) { Platform.runLater(() -> tray.menuAt(fx(at.icon(), at), at.edge(), fx(at.work(), at), keyboard)); }

    @Override public void balloon(boolean clicked) { Platform.runLater(() -> tray.balloonEnded(clicked)); }

    @Override public void restyle(int newSize, boolean light) {
        Platform.runLater(() -> {
            size = newSize;
            theme = light ? Theme.LIGHT : Theme.DARK;
            redraw();
        });
    }

    NativeIcon icon(Image image, int px) {
        return made.computeIfAbsent(new Key(image, px), k -> NativeIcon.argb(FxImages.argb(k.image(), px), px, px));
    }

    void trim() {
        var it = made.entrySet().iterator();
        while (made.size() > KEEP && it.hasNext()) {
            var e = it.next();
            if (e.getValue() == shown) continue;
            e.getValue().close();
            it.remove();
        }
    }

    /// A physical rectangle of the anchor's monitor in that JavaFX screen's units. The screen is the
    /// one whose size at its own scale is the monitor's; with several alike, the nearest.
    static Rectangle2D fx(Rect r, Anchor at) {
        var m = at.monitor();
        var screen = Screen.getScreens().stream()
            .filter(s -> Math.abs(s.getBounds().getWidth() * s.getOutputScaleX() - m.width()) < 2
                && Math.abs(s.getBounds().getHeight() * s.getOutputScaleY() - m.height()) < 2)
            .min(Comparator.comparingDouble(s -> Math.hypot(s.getBounds().getMinX() * s.getOutputScaleX() - m.left(),
                s.getBounds().getMinY() * s.getOutputScaleY() - m.top())))
            .orElse(Screen.getPrimary());
        var b = screen.getBounds();
        var sx = screen.getOutputScaleX();
        var sy = screen.getOutputScaleY();
        return new Rectangle2D(b.getMinX() + (r.left() - m.left()) / sx, b.getMinY() + (r.top() - m.top()) / sy, r.width() / sx, r.height() / sy);
    }

    record Key(Image image, int size) {}
}
