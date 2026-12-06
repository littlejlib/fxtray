package littlejlib.fxtray;

import javafx.animation.*;
import javafx.application.Platform;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.text.*;
import javafx.stage.*;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.scene.paint.Color;
import littlejlib.fxtray.win.Edge;

import static littlejlib.fxtray.MenuLook.*;

/// The tray menu, drawn by JavaFX: a transparent always-on-top window owned by a hidden utility
/// window (so it has no taskbar button), built once, warmed up at install, shown again each time.
/// Keys, and no letter or digit acts: Up and Down move (wrapping), Home and End jump, Enter (unless
/// switched off) and F2 run the highlighted row, Esc closes. An Enter still held from the keystroke
/// that opened the menu runs nothing.
final class TrayMenu {

    static final double INSET = 14;
    static final AtomicInteger COUNT = new AtomicInteger();

    final FxTray tray;
    final String title = "fxtray menu " + ProcessHandle.current().pid() + " " + COUNT.incrementAndGet();
    final List<Row> rows = new ArrayList<>();
    Stage owner, stage;
    StackPane root;
    VBox card;
    Label status;
    String shown;
    int selected = -1;
    long closedAt;
    boolean keyboard, enterHeld;

    TrayMenu(FxTray tray) { this.tray = tray; }

    boolean isShowing() { return stage != null && stage.isShowing(); }

    /// Opens against the icon, or closes it when open, as a platform menu does.
    void toggle(Rectangle2D icon, Edge edge, Rectangle2D work, boolean byKey) {
        if (isShowing()) { close(); return; }
        if (System.currentTimeMillis() - closedAt < 250) return;
        show(icon, edge, work, byKey);
    }

    /// Shown first at opacity 0, then measured and placed: a hidden window's scene has let go of its
    /// stylesheets, so measuring it before showing prints "Could not resolve" lookups and may misjudge the size.
    void show(Rectangle2D icon, Edge edge, Rectangle2D work, boolean byKey) {
        build();
        refresh();
        keyboard = byKey;
        enterHeld = tray.backend.enterHeld();
        stage.setOpacity(0);
        stage.show();
        root.applyCss();
        root.layout();
        stage.sizeToScene();
        var p = Placement.card(icon, edge, work, root.prefWidth(-1) - 2 * INSET, root.prefHeight(-1) - 2 * INSET);
        stage.setX(p.getX() - INSET);
        stage.setY(p.getY() - INSET);
        stage.setOpacity(1);
        stage.toFront();
        stage.requestFocus();
        tray.backend.front(stage);
        if (!rows.isEmpty()) select(0);
    }

    /// Builds the window off-screen and shows it once, invisibly, so the first real open is fast
    /// (about 1.4 s for the first window of a run, 40 to 130 ms afterwards).
    void prewarm() {
        build();
        refresh();
        shown = null;
        stage.setOpacity(0);
        stage.setX(-32000);
        stage.setY(-32000);
        stage.show();
        Platform.runLater(() -> { stage.hide(); stage.setOpacity(1); });
    }

    void close() {
        if (!isShowing()) return;
        closedAt = System.currentTimeMillis();
        stage.hide();
    }

    /// Rows are built again only when an item's text or disabled state changed.
    void refresh() {
        var line = tray.status == null ? "" : tray.status.get();
        status.setText(line == null ? "" : line);
        status.setManaged(!status.getText().isBlank());
        var list = tray.items.get();
        var signature = String.join("|", list.stream().map(m -> m instanceof SeparatorMenuItem ? "-" : m.getText() + m.isDisable()).toList());
        if (!signature.equals(shown)) { shown = signature; rows(list); }
        else rows.replaceAll(r -> new Row(list.get(r.index()), r.box(), r.index()));
        if (selected >= 0 && selected < rows.size()) highlight(rows.get(selected).box(), brand(), false);
        selected = -1;
    }

    void build() {
        if (stage != null) return;
        owner = hiddenOwner();
        stage = new Stage(StageStyle.TRANSPARENT);
        stage.initOwner(owner);
        stage.setAlwaysOnTop(true);
        stage.setTitle(title);
        status = status();
        card = card();
        card.getChildren().add(header(tray.headerIcon(), tray.name, brand(), status));
        root = new StackPane(card);
        root.setPadding(new Insets(INSET));
        root.setBackground(Background.EMPTY);
        var scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::onKey);
        scene.addEventFilter(KeyEvent.KEY_RELEASED, e -> { if (e.getCode() == KeyCode.ENTER) enterHeld = false; e.consume(); });
        stage.setScene(scene);
        stage.focusedProperty().addListener((o, was, now) -> { if (was && !now) close(); });
        var leave = new PauseTransition(Duration.seconds(1.2));
        leave.setOnFinished(e -> { if (!stage.isFocused()) close(); });
        root.setOnMouseExited(e -> leave.playFromStart());
        root.setOnMouseEntered(e -> leave.stop());
    }

    void onKey(KeyEvent e) {
        switch (e.getCode()) {
            case ESCAPE -> { close(); if (keyboard) tray.backend.focusTray(); }
            case DOWN -> move(1);
            case UP -> move(-1);
            case HOME -> { if (!rows.isEmpty()) select(0); }
            case END -> { if (!rows.isEmpty()) select(rows.size() - 1); }
            case F2 -> runSelected();
            case ENTER -> { if (tray.enterRuns && !enterHeld) runSelected(); }
            default -> {}
        }
        e.consume();
    }

    void rows(List<MenuItem> list) {
        rows.clear();
        card.getChildren().remove(1, card.getChildren().size());
        for (var i = 0; i < list.size(); i++) {
            var m = list.get(i);
            if (m instanceof SeparatorMenuItem) { card.getChildren().add(separator()); continue; }
            var box = row(m.getText(), m.isDisable());
            card.getChildren().add(box);
            if (m.isDisable()) continue;
            var index = rows.size();
            rows.add(new Row(m, box, i));
            box.setOnMouseEntered(e -> select(index));
            box.setOnMouseClicked(e -> run(rows.get(index)));
        }
        card.getChildren().add(legend(key("↑", () -> move(-1)), key("↓ choose", () -> move(1)),
            key(tray.enterRuns ? "Enter run" : "F2 run", this::runSelected), key("Esc close", this::close)));
    }

    void move(int step) {
        if (rows.isEmpty()) return;
        select(selected < 0 ? (step > 0 ? 0 : rows.size() - 1) : Math.floorMod(selected + step, rows.size()));
    }

    void select(int index) {
        if (selected >= 0 && selected < rows.size()) highlight(rows.get(selected).box(), brand(), false);
        selected = index;
        highlight(rows.get(index).box(), brand(), true);
    }

    void runSelected() { if (selected >= 0 && selected < rows.size()) run(rows.get(selected)); }

    void run(Row r) {
        close();
        Platform.runLater(r.item()::fire);
    }

    Color brand() { return Color.web(tray.color); }

    /// A transparent utility window that owns the menu, so the menu has no taskbar button.
    static Stage hiddenOwner() {
        var s = new Stage(StageStyle.UTILITY);
        s.setOpacity(0);
        s.setWidth(1);
        s.setHeight(1);
        s.setX(-32000);
        s.setY(-32000);
        s.setScene(new Scene(new Region()));
        s.show();
        return s;
    }

    record Row(MenuItem item, HBox box, int index) {}
}
