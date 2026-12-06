package littlejlib.fxtray;

import java.io.IOException;
import java.nio.file.Path;

import littlejlib.fxtray.win.Shell;

/// Opens a file, folder or URL in the desktop's own app, in place of java.awt.Desktop: ShellExecute
/// on Windows, `open` on macOS, `xdg-open` elsewhere. False when it could not be started.
public final class Open {

    public static boolean file(Path path) { return target(path.toAbsolutePath().toString()); }

    public static boolean uri(String uri) { return target(uri); }

    static boolean target(String target) {
        if (FxTray.windows()) return Shell.open(target);
        var mac = System.getProperty("os.name", "").startsWith("Mac");
        try {
            new ProcessBuilder(mac ? "open" : "xdg-open", target).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            return true;
        } catch (IOException e) { return false; }
    }

    private Open() {}
}
