package littlejlib.fxtray;

import javafx.geometry.*;
import javafx.scene.Cursor;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.text.*;

/// How the tray menu is drawn: a white card with a soft shadow, a glass header in the app's colour
/// with its icon, name and status line, plain rows, a key legend. Built from JavaFX's own typed
/// backgrounds and borders, so there is no CSS text to drift.
final class MenuLook {

    static final Color
        LINE = Color.web("#c8c8c8"),
        TEXT = Color.web("#1f1f1f"),
        GREY = Color.web("#a0a0a0"),
        RULE = Color.web("#e4e4e4"),
        HINT = Color.web("#808080");
    static final CornerRadii ROUND = new CornerRadii(10), TOP = new CornerRadii(10, 10, 0, 0, false);

    static VBox card() {
        var card = new VBox();
        card.setBackground(fill(Color.WHITE, ROUND));
        card.setBorder(new Border(new BorderStroke(LINE, BorderStrokeStyle.SOLID, ROUND, BorderWidths.DEFAULT)));
        card.setEffect(new DropShadow(14, Color.rgb(0, 0, 0, 0.30)));
        card.setMinWidth(300);
        card.setPadding(new Insets(0, 0, 4, 0));
        return card;
    }

    static VBox header(Image icon, String title, Color brand, Label status) {
        var view = new ImageView(icon);
        view.setFitWidth(30);
        view.setFitHeight(30);
        view.setPreserveRatio(true);
        view.setSmooth(true);
        var plate = new StackPane(view);
        plate.setPadding(new Insets(2));
        plate.setBackground(fill(Color.WHITE, new CornerRadii(7)));
        var name = label(title.toUpperCase(), 15, Color.WHITE);
        name.setFont(Font.font(null, FontWeight.BOLD, 15));
        var row = new HBox(10, plate, new VBox(1, name, status));
        row.setAlignment(Pos.CENTER_LEFT);
        var band = new VBox(row);
        band.setPadding(new Insets(9, 14, 9, 12));
        band.setBackground(fill(glass(brand), TOP));
        VBox.setMargin(band, new Insets(0, 0, 4, 0));
        return band;
    }

    static Label status() {
        var l = label("", 11, Color.WHITE);
        l.setWrapText(true);
        l.setMaxWidth(360);
        l.visibleProperty().bind(l.managedProperty());
        return l;
    }

    static HBox row(String text, boolean disabled) {
        var box = new HBox(label(text, 13, disabled ? GREY : TEXT));
        box.setPadding(new Insets(6, 16, 6, 16));
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    static Region separator() {
        var r = new Region();
        r.setMinHeight(1);
        r.setMaxHeight(1);
        r.setBackground(fill(RULE, CornerRadii.EMPTY));
        VBox.setMargin(r, new Insets(4, 10, 4, 10));
        return r;
    }

    /// Each key of the legend is also a button for the same action.
    static HBox legend(Label... keys) {
        var box = new HBox(10, keys);
        box.setPadding(new Insets(4, 16, 2, 16));
        return box;
    }

    static Label key(String text, Runnable action) {
        var l = label(text, 10, HINT);
        l.setCursor(Cursor.HAND);
        l.setOnMouseClicked(e -> action.run());
        return l;
    }

    static void highlight(Region box, Color brand, boolean on) {
        box.setBackground(on ? fill(Color.color(brand.getRed(), brand.getGreen(), brand.getBlue(), 0.16), CornerRadii.EMPTY) : null);
    }

    static Label label(String text, double size, Color color) {
        var l = new Label(text);
        l.setMnemonicParsing(false);
        l.setFont(Font.font(size));
        l.setTextFill(color);
        return l;
    }

    /// The colour as glass: a top-to-bottom gradient from a lighter to a deeper shade.
    static Paint glass(Color c) {
        return new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
            new Stop(0, c.deriveColor(0, 0.85, 1.35, 1)), new Stop(1, c.deriveColor(0, 1.05, 0.85, 1)));
    }

    static Background fill(Paint p, CornerRadii r) { return new Background(new BackgroundFill(p, r, Insets.EMPTY)); }

    private MenuLook() {}
}
