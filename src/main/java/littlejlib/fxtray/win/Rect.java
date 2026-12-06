package littlejlib.fxtray.win;

import java.lang.foreign.MemorySegment;

import static java.lang.foreign.ValueLayout.JAVA_INT;

/// A screen rectangle in physical pixels, right and bottom exclusive, as Windows' RECT.
public record Rect(int left, int top, int right, int bottom) {

    public Rect {
        if (right < left || bottom < top) throw new IllegalArgumentException("not a rectangle: " + left + "," + top + " to " + right + "," + bottom);
    }

    public static Rect at(int x, int y) { return new Rect(x, y, x + 1, y + 1); }

    static Rect of(MemorySegment s, long offset) {
        return new Rect(s.get(JAVA_INT, offset), s.get(JAVA_INT, offset + 4), s.get(JAVA_INT, offset + 8), s.get(JAVA_INT, offset + 12));
    }

    public int width() { return right - left; }

    public int height() { return bottom - top; }
}
