package littlejlib.fxtray;

import javafx.geometry.Rectangle2D;
import littlejlib.fxtray.win.Edge;
import org.junit.jupiter.api.Test;

import static littlejlib.fxtray.Placement.GAP;
import static org.junit.jupiter.api.Assertions.assertEquals;

class PlacementTest {

    static final double W = 300, H = 200;

    @Test void bottomTaskbarOpensAboveItCentredOnTheIcon() {
        var work = new Rectangle2D(0, 0, 1536, 816);
        var p = Placement.card(new Rectangle2D(1200, 830, 24, 24), Edge.BOTTOM, work, W, H);
        assertEquals(1212 - W / 2, p.getX());
        assertEquals(816 - H - GAP, p.getY());
    }

    @Test void bottomTaskbarKeepsTheCardInsideTheRightEdge() {
        var work = new Rectangle2D(0, 0, 1536, 816);
        var p = Placement.card(new Rectangle2D(1500, 830, 24, 24), Edge.BOTTOM, work, W, H);
        assertEquals(1536 - W - GAP, p.getX());
    }

    @Test void leftTaskbarOpensBesideItAgainstTheIcon() {
        var work = new Rectangle2D(122, 0, 1414, 864);
        var p = Placement.card(new Rectangle2D(40, 700, 24, 24), Edge.LEFT, work, W, H);
        assertEquals(122 + GAP, p.getX());
        assertEquals(712 - H / 2, p.getY());
    }

    @Test void leftTaskbarIconNearTheBottomKeepsTheCardOnScreen() {
        var work = new Rectangle2D(122, 0, 1414, 864);
        var p = Placement.card(new Rectangle2D(40, 840, 24, 24), Edge.LEFT, work, W, H);
        assertEquals(864 - H - GAP, p.getY());
    }

    @Test void topTaskbarOpensBelowIt() {
        var work = new Rectangle2D(0, 48, 1536, 816);
        var p = Placement.card(new Rectangle2D(1200, 10, 24, 24), Edge.TOP, work, W, H);
        assertEquals(48 + GAP, p.getY());
    }

    @Test void rightTaskbarOpensToItsLeft() {
        var work = new Rectangle2D(0, 0, 1414, 864);
        var p = Placement.card(new Rectangle2D(1450, 700, 24, 24), Edge.RIGHT, work, W, H);
        assertEquals(1414 - W - GAP, p.getX());
    }

    @Test void unknownEdgePutsTheBottomRightCornerAtThePoint() {
        var work = new Rectangle2D(0, 0, 1536, 864);
        var p = Placement.card(new Rectangle2D(1000, 600, 1, 1), Edge.UNKNOWN, work, W, H);
        assertEquals(1001 - W, p.getX());
        assertEquals(600 - H, p.getY());
    }

    @Test void unknownEdgeWithNoRoomAboveOpensBelow() {
        var work = new Rectangle2D(0, 0, 1536, 864);
        var p = Placement.card(new Rectangle2D(1000, 20, 1, 1), Edge.UNKNOWN, work, W, H);
        assertEquals(21, p.getY());
    }
}
