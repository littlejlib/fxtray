package littlejlib.fxtray;

import java.time.LocalTime;
import java.util.List;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Label;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;

import static littlejlib.fxtray.FxTray.item;

/// A tray app to try by hand on a real desktop: every event is printed and shown in its window.
///     java --enable-native-access=ALL-UNNAMED -cp <classes, test-classes, javafx> littlejlib.fxtray.TrayHandTrial
public final class TrayHandTrial {

    static final String STEPS = String.join("\n",
        "1. Right-click the blue 'f' tray icon: the menu opens beside the taskbar, against the icon.",
        "2. Up and Down move, Enter runs, Esc closes; letters do nothing.",
        "3. Win+B, then the arrows to the icon, then Enter: the menu opens with the keyboard in it.",
        "4. Esc there gives the keyboard back to the tray icons.",
        "5. 'Show a balloon', then click the balloon: its click is reported below.",
        "6. 'Exit' takes the icon away and ends the trial.");

    final Label log = new Label();
    FxTray tray;
    Stage window;
    int balloons;

    public static void main(String[] args) { Platform.startup(() -> new TrayHandTrial().start()); }

    void start() {
        window = new Stage();
        window.setTitle("fxtray hand trial");
        window.getIcons().setAll(FxImages.windowIcons(TrayHandTrial::draw));
        var steps = new Label(STEPS);
        log.setWrapText(true);
        var box = new javafx.scene.layout.VBox(12, steps, log);
        box.setPadding(new Insets(16));
        window.setScene(new Scene(box, 620, 360));
        window.setOnCloseRequest(e -> say("window closed; the trial lives on in the tray"));
        tray = FxTray.of("fxtray trial")
            .icon(TrayHandTrial::draw)
            .tooltip(() -> "fxtray trial: " + balloons + " balloon(s)")
            .status(() -> "hand trial, " + LocalTime.now().withNano(0))
            .items(() -> List.of(
                item("Open the trial window", this::show),
                item("Show a balloon", this::balloon),
                item("Show a quiet balloon", this::quiet),
                new SeparatorMenuItem(),
                item("Exit", this::exit)))
            .onClick(this::show);
        say("installed: " + tray.install());
        window.show();
    }

    void show() { say("left click or 'Open': window shown"); window.show(); window.toFront(); }

    void balloon() { balloons++; tray.refresh(); say("balloon " + balloons + " shown"); tray.balloon("fxtray trial", "Balloon " + balloons + ": click me.", false, () -> say("balloon clicked")); }

    void quiet() { balloons++; tray.refresh(); say("quiet balloon " + balloons + " shown"); tray.balloon("fxtray trial", "Quiet balloon " + balloons + ": no sound.", true, () -> say("quiet balloon clicked")); }

    void exit() { say("exit"); tray.remove(); Platform.exit(); }

    void say(String what) {
        var line = LocalTime.now().withNano(0) + "  " + what;
        System.out.println(line);
        log.setText(line + "\n" + log.getText());
    }

    /// A blue disc with a white "f", drawn at the exact size asked.
    static Image draw(int size, Theme theme) {
        var c = new Canvas(size, size);
        var g = c.getGraphicsContext2D();
        g.setFill(Color.web("#2e6da8"));
        g.fillOval(0, 0, size, size);
        g.setFill(Color.WHITE);
        g.setFont(Font.font("Segoe UI", FontWeight.BOLD, size * 0.72));
        g.setTextAlign(TextAlignment.CENTER);
        g.fillText("f", size / 2.0, size * 0.76);
        var p = new SnapshotParameters();
        p.setFill(Color.TRANSPARENT);
        return c.snapshot(p, null);
    }
}
