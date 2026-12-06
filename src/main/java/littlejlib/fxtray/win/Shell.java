package littlejlib.fxtray.win;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;

import static littlejlib.fxtray.win.Win32.*;

/// Opens a file, folder or URL the way Explorer would (ShellExecuteW "open"), in place of
/// java.awt.Desktop.
public final class Shell {

    public static boolean open(String target) {
        try (var a = Arena.ofConfined()) {
            var r = (MemorySegment) ShellExecuteW.invokeExact(NULL, wide(a, "open"), wide(a, target), NULL, NULL, 1);
            return r.address() > 32;
        } catch (Throwable t) { return false; }
    }

    private Shell() {}
}
