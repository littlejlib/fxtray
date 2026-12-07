package littlejlib.fxtray;

import java.io.IOException;

import javafx.geometry.Rectangle2D;
import javafx.stage.Stage;
import littlejlib.fxtray.mac.MacListener;
import littlejlib.fxtray.mac.MacTray;
import littlejlib.fxtray.win.Edge;

import static littlejlib.fxtray.Screens.work;

/// FxTray on macOS: an NSStatusItem through the Objective-C runtime, no java.awt. The icon is drawn
/// at twice the bar's 18 points for Retina, for the menu bar's own light or dark; the menu opens below
/// the bar, against the item. A balloon is a notification from osascript, whose click is not reported.
final class MacBackend implements Backend, MacListener {

    static final double POINTS = 18;

    final FxTray tray;
    final MacTray item = new MacTray(this);

    MacBackend(FxTray tray) { this.tray = tray; }

    @Override public boolean install() { return item.start(png(), POINTS, tray.tooltipText()); }

    @Override public void redraw() { item.icon(png(), POINTS); }

    @Override public void tooltip(String text) { item.tooltip(text); }

    @Override public void balloon(String title, String text, boolean quiet) {
        var script = "display notification " + quoted(text) + " with title " + quoted(title) + (quiet ? "" : " sound name \"default\"");
        try { new ProcessBuilder("osascript", "-e", script).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start(); }
        catch (IOException ignored) {}
    }

    @Override public void remove() { item.remove(); }

    @Override public void front(Stage menu) { MacTray.activate(); }

    @Override public void focusTray() {}

    @Override public boolean enterHeld() { return false; }

    @Override public void click(double x, double y, double w, double h) { tray.clicked(new Rectangle2D(x, y, w, h), Edge.TOP, work(x, y)); }

    @Override public void menu(double x, double y, double w, double h) { tray.menuAt(new Rectangle2D(x, y, w, h), Edge.TOP, work(x, y), false); }

    byte[] png() {
        var px = (int) (POINTS * 2);
        return Png.encode(FxImages.argb(tray.drawer.draw(px, MacTray.darkMenuBar() ? Theme.DARK : Theme.LIGHT), px), px, px);
    }

    static String quoted(String s) { return "\"" + (s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"")) + "\""; }
}
