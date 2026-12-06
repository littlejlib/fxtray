package littlejlib.fxtray;

import java.util.ArrayList;
import java.util.List;

import javafx.stage.Stage;

/// A backend that only records what the menu asked of it.
final class FakeBackend implements Backend {

    final List<String> calls = new ArrayList<>();
    boolean enterDown;

    @Override public boolean install() { calls.add("install"); return true; }
    @Override public void redraw() { calls.add("redraw"); }
    @Override public void tooltip(String text) { calls.add("tooltip " + text); }
    @Override public void balloon(String title, String text, boolean quiet) { calls.add("balloon " + title); }
    @Override public void remove() { calls.add("remove"); }
    @Override public void front(Stage menu) { calls.add("front"); }
    @Override public void focusTray() { calls.add("focusTray"); }
    @Override public boolean enterHeld() { return enterDown; }
}
