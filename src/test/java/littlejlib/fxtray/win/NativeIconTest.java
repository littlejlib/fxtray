package littlejlib.fxtray.win;

import java.lang.foreign.MemorySegment;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import static org.junit.jupiter.api.Assertions.*;

@EnabledOnOs(OS.WINDOWS)
class NativeIconTest {

    @Test void fromPixels() {
        var px = new int[20 * 20];
        Arrays.fill(px, 0xC0336699);
        try (var icon = NativeIcon.argb(px, 20, 20)) {
            assertNotEquals(MemorySegment.NULL, icon.handle);
            assertEquals(20, icon.width);
        }
    }

    @Test void fromPng() {
        var px = new int[24 * 24];
        Arrays.fill(px, 0xFFAA2200);
        try (var icon = NativeIcon.png(littlejlib.fxtray.Png.encode(px, 24, 24), 24)) {
            assertNotEquals(MemorySegment.NULL, icon.handle);
        }
    }

    @Test void tooFewPixelsIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> NativeIcon.argb(new int[10], 20, 20));
    }

    @Test void theTaskbarAnswers() {
        var size = Geometry.iconSize();
        assertTrue(size >= 16 && size <= 64, "icon size " + size);
        assertTrue(Geometry.largeIconSize() > size);
    }
}
