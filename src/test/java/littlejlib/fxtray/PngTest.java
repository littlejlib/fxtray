package littlejlib.fxtray;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.zip.Inflater;

import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PngTest {

    static final int[] PX = { 0xFF102030, 0x80FFFFFF, 0x00000000, 0xFF00FF00, 0x4080C0FF, 0xFFFFFFFF };

    /// The rows inside IDAT, inflated by the JDK: exactly the pixels given, as RGBA after a 0 filter byte.
    @Test void theCompressedRowsAreExactlyThePixels() throws Exception {
        var png = ByteBuffer.wrap(Png.encode(PX, 3, 2));
        png.position(8 + 12 + 13);
        var length = png.getInt();
        assertEquals("IDAT", new String(new byte[] { png.get(), png.get(), png.get(), png.get() }));
        var idat = new byte[length];
        png.get(idat);
        var inflater = new Inflater();
        inflater.setInput(idat);
        var out = new ByteArrayOutputStream();
        var buf = new byte[256];
        while (!inflater.finished()) out.write(buf, 0, inflater.inflate(buf));
        var rows = out.toByteArray();
        assertEquals(2 * (1 + 3 * 4), rows.length);
        assertEquals(0, rows[0]);
        assertArrayEquals(new byte[] { 0x10, 0x20, 0x30, (byte) 0xFF }, Arrays.copyOfRange(rows, 1, 5));
        assertArrayEquals(new byte[] { (byte) 0x80, (byte) 0xC0, (byte) 0xFF, 0x40 }, Arrays.copyOfRange(rows, 13 + 1 + 4, 13 + 1 + 8));
    }

    /// JavaFX reads it; it keeps pixels premultiplied, so a half-transparent channel may come back one or two off.
    @Test void javafxReadsIt() {
        var png = Png.encode(PX, 3, 2);
        var back = Fx.on(() -> {
            var img = new Image(new ByteArrayInputStream(png));
            assertFalse(img.isError(), "JavaFX could not read the PNG");
            assertEquals(3, img.getWidth());
            var out = new int[6];
            img.getPixelReader().getPixels(0, 0, 3, 2, PixelFormat.getIntArgbInstance(), out, 0, 3);
            return out;
        });
        for (var i = 0; i < PX.length; i++)
            for (var shift = 0; shift < 32; shift += 8)
                assertTrue(Math.abs((PX[i] >>> shift & 0xFF) - (back[i] >>> shift & 0xFF)) <= 2, "pixel " + i + ": " + Integer.toHexString(back[i]));
    }
}
