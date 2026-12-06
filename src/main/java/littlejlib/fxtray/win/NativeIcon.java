package littlejlib.fxtray.win;

import java.lang.foreign.*;

import static java.lang.foreign.ValueLayout.*;
import static littlejlib.fxtray.win.Win32.*;

/// An icon handle (HICON), made from pixels or from a PNG. The maker owns it: close it when no
/// tray shows it any more. NativeTray never destroys an icon it was given.
public final class NativeIcon implements AutoCloseable {

    final MemorySegment handle;
    public final int width, height;
    volatile boolean closed;

    NativeIcon(MemorySegment handle, int width, int height) {
        this.handle = handle;
        this.width = width;
        this.height = height;
    }

    /// From straight-alpha ARGB pixels, row by row from the top, as JavaFX's PixelReader gives them:
    /// a 32-bit top-down DIB section and an all-zero 1-bit mask, then CreateIconIndirect (as AWT does).
    public static NativeIcon argb(int[] argb, int width, int height) {
        if (argb.length < width * height) throw new IllegalArgumentException("need " + width * height + " pixels, got " + argb.length);
        try (var a = Arena.ofConfined()) {
            var bmi = a.allocate(40, 4);
            bmi.set(JAVA_INT, 0, 40);
            bmi.set(JAVA_INT, 4, width);
            bmi.set(JAVA_INT, 8, -height);
            bmi.set(JAVA_SHORT, 12, (short) 1);
            bmi.set(JAVA_SHORT, 14, (short) 32);
            var bitsOut = a.allocate(ADDRESS);
            var color = (MemorySegment) CreateDIBSection.invokeExact(NULL, bmi, 0, bitsOut, NULL, 0);
            if (color.equals(NULL)) throw new IllegalStateException("CreateDIBSection failed");
            var bits = bitsOut.get(ADDRESS, 0).reinterpret((long) width * height * 4);
            MemorySegment.copy(argb, 0, bits, JAVA_INT_UNALIGNED, 0, width * height);
            var mask = (MemorySegment) CreateBitmap.invokeExact(width, height, 1, 1, a.allocate((width + 15) / 16 * 2L * height));
            var info = a.allocate(32, 8);
            info.set(JAVA_INT, 0, 1);
            info.set(ADDRESS, 16, mask);
            info.set(ADDRESS, 24, color);
            var icon = (MemorySegment) CreateIconIndirect.invokeExact(info);
            var c = (int) DeleteObject.invokeExact(color);
            var m = (int) DeleteObject.invokeExact(mask);
            if (icon.equals(NULL)) throw new IllegalStateException("CreateIconIndirect failed");
            return new NativeIcon(icon, width, height);
        } catch (Throwable t) { throw fail(t); }
    }

    /// From PNG bytes, decoded by Windows at `size` pixels (CreateIconFromResourceEx); no pixel code.
    public static NativeIcon png(byte[] png, int size) {
        try (var a = Arena.ofConfined()) {
            var icon = (MemorySegment) CreateIconFromResourceEx.invokeExact(a.allocateFrom(JAVA_BYTE, png), png.length, 1, 0x00030000, size, size, 0);
            if (icon.equals(NULL)) throw new IllegalArgumentException("Windows could not read the PNG");
            return new NativeIcon(icon, size, size);
        } catch (Throwable t) { throw fail(t); }
    }

    @Override public void close() {
        if (closed) return;
        closed = true;
        try { var r = (int) DestroyIcon.invokeExact(handle); } catch (Throwable ignored) {}
    }
}
