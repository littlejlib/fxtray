package littlejlib.fxtray;

import java.util.ArrayList;
import java.util.List;

import javafx.event.Event;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Screen;
import littlejlib.fxtray.win.Edge;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static littlejlib.fxtray.FxTray.item;
import static org.junit.jupiter.api.Assertions.*;

/// The menu's keys, through the test seam: a real TrayMenu on the headless platform, a fake backend,
/// key events fired at its scene.
class TrayMenuTest {

    final List<String> ran = new ArrayList<>();
    FakeBackend backend;
    FxTray tray;

    @BeforeEach void menu() {
        ran.clear();
        backend = new FakeBackend();
        tray = FxTray.of("test").icon(new WritableImage(16, 16)).items(() -> {
            var off = item("Off", () -> ran.add("Off"));
            off.setDisable(true);
            return List.<MenuItem>of(item("One", () -> ran.add("One")), new SeparatorMenuItem(), off, item("Two", () -> ran.add("Two")));
        });
        tray.backend = backend;
        Fx.run(() -> tray.menu = new TrayMenu(tray));
    }

    void open(boolean byKey) {
        Fx.run(() -> {
            var work = Screen.getPrimary().getVisualBounds();
            tray.menu.show(new Rectangle2D(work.getMinX(), work.getMaxY() - 30, 24, 24), Edge.LEFT, work, byKey);
        });
    }

    void press(KeyCode... keys) {
        for (var k : keys) Fx.run(() -> Event.fireEvent(tray.menu.root, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", k, false, false, false, false)));
        Fx.settle();
    }

    void release(KeyCode k) { Fx.run(() -> Event.fireEvent(tray.menu.root, new KeyEvent(KeyEvent.KEY_RELEASED, "", "", k, false, false, false, false))); }

    @Test void opensWithTheFirstRowHighlightedAndTakesTheFocus() {
        open(false);
        assertTrue(Fx.on(tray.menu::isShowing));
        assertEquals(0, tray.menu.selected);
        assertTrue(backend.calls.contains("front"));
    }

    @Test void enterRunsTheHighlightedRowAndCloses() {
        open(false);
        press(KeyCode.ENTER);
        assertEquals(List.of("One"), ran);
        assertFalse(Fx.on(tray.menu::isShowing));
    }

    @Test void downSkipsTheDisabledRowAndWraps() {
        open(false);
        press(KeyCode.DOWN);
        assertEquals(1, tray.menu.selected);
        press(KeyCode.DOWN, KeyCode.F2);
        assertEquals(List.of("One"), ran);
    }

    @Test void homeAndEndJump() {
        open(false);
        press(KeyCode.END, KeyCode.F2);
        assertEquals(List.of("Two"), ran);
    }

    @Test void noLetterOrDigitActs() {
        open(false);
        press(KeyCode.O, KeyCode.T, KeyCode.DIGIT1, KeyCode.SPACE, KeyCode.Y);
        assertEquals(List.of(), ran);
        assertTrue(Fx.on(tray.menu::isShowing));
    }

    @Test void withEnterOffOnlyF2Runs() {
        tray.enterRuns(false);
        open(false);
        press(KeyCode.ENTER);
        assertEquals(List.of(), ran);
        press(KeyCode.F2);
        assertEquals(List.of("One"), ran);
    }

    @Test void anEnterStillHeldFromTheOpeningKeystrokeRunsNothing() {
        backend.enterDown = true;
        open(true);
        press(KeyCode.ENTER, KeyCode.ENTER);
        assertEquals(List.of(), ran);
        release(KeyCode.ENTER);
        press(KeyCode.ENTER);
        assertEquals(List.of("One"), ran);
    }

    @Test void escClosesAndGivesTheKeyboardBackWhenOpenedFromIt() {
        open(true);
        press(KeyCode.ESCAPE);
        assertFalse(Fx.on(tray.menu::isShowing));
        assertTrue(backend.calls.contains("focusTray"));
    }

    @Test void escAfterAMouseOpenLeavesTheFocusAlone() {
        open(false);
        press(KeyCode.ESCAPE);
        assertFalse(backend.calls.contains("focusTray"));
    }
}
