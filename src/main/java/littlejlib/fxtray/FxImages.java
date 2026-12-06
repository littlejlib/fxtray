package littlejlib.fxtray;

import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.*;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.stream.IntStream;
import javafx.scene.paint.Color;

/// Pixels out of JavaFX images, and window icons that Windows really shows.
public final class FxImages {

    /// The image's straight-alpha ARGB pixels at exactly `size` by `size`; another size is scaled down
    /// in halving steps, so a 16 px icon is not a blur of a 256 px picture. JavaFX thread.
    public static int[] argb(Image image, int size) {
        var img = image;
        while (img.getWidth() / 2 >= size && img.getHeight() / 2 >= size) img = scaled(img, (int) img.getWidth() / 2, (int) img.getHeight() / 2);
        if ((int) img.getWidth() != size || (int) img.getHeight() != size) img = scaled(img, size, size);
        var px = new int[size * size];
        img.getPixelReader().getPixels(0, 0, size, size, PixelFormat.getIntArgbInstance(), px, 0, size);
        return px;
    }

    static Image scaled(Image src, int w, int h) {
        var c = new Canvas(w, h);
        var g = c.getGraphicsContext2D();
        g.setImageSmoothing(true);
        g.drawImage(src, 0, 0, w, h);
        var p = new SnapshotParameters();
        p.setFill(Color.TRANSPARENT);
        return c.snapshot(p, null);
    }

    /// An image a Stage on Windows really shows. JavaFX silently ignores a drawn (writable) image in
    /// `stage.getIcons()`: the title bar and taskbar keep the generic window glyph. One decoded from
    /// PNG works, so the pixels go through Png in memory. JavaFX thread.
    public static Image windowIcon(Image drawn) {
        var w = (int) drawn.getWidth();
        var h = (int) drawn.getHeight();
        var px = new int[w * h];
        drawn.getPixelReader().getPixels(0, 0, w, h, PixelFormat.getIntArgbInstance(), px, 0, w);
        return new Image(new ByteArrayInputStream(Png.encode(px, w, h)));
    }

    /// Every window icon a Stage wants, drawn by the tray's drawer at each size: `stage.getIcons().setAll(...)`.
    public static List<Image> windowIcons(IconDrawer drawer) {
        return IntStream.of(16, 20, 24, 32, 40, 48, 64, 256).mapToObj(s -> windowIcon(drawer.draw(s, Theme.LIGHT))).toList();
    }

    private FxImages() {}
}
