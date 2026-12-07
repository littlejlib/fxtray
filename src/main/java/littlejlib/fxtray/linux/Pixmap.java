package littlejlib.fxtray.linux;

/// One size of the icon, straight-alpha ARGB pixels row by row from the top. StatusNotifierItem
/// sends several sizes and the panel picks the one that fits.
public record Pixmap(int size, int[] argb) {

    public Pixmap {
        if (size <= 0 || argb.length != size * size) throw new IllegalArgumentException("need " + size + "x" + size + " pixels, got " + argb.length);
    }

    /// ARGB32 in network byte order, as the StatusNotifierItem spec wants: A, R, G, B per pixel.
    byte[] bigEndian() {
        var out = new byte[argb.length * 4];
        for (var i = 0; i < argb.length; i++) {
            var p = argb[i];
            out[i * 4] = (byte) (p >>> 24);
            out[i * 4 + 1] = (byte) (p >> 16);
            out[i * 4 + 2] = (byte) (p >> 8);
            out[i * 4 + 3] = (byte) p;
        }
        return out;
    }
}
