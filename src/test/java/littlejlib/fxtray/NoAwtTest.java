package littlejlib.fxtray;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// The two layering rules, checked on the sources: no java.awt or javax.imageio outside the
/// fallback, and no JavaFX in the native layer (so a native image without JavaFX can use it).
class NoAwtTest {

    static final Path MAIN = Path.of("src/main/java/littlejlib/fxtray");

    @Test void nothingTouchesAwt() throws IOException {
        assertEquals("[]", offenders(MAIN, "java.awt|javax.imageio"));
        assertEquals(false, Files.readString(Path.of("src/main/java/module-info.java")).contains("java.desktop"));
    }

    @Test void theNativeLayersHaveNoJavafx() throws IOException {
        assertEquals("[]", offenders(MAIN.resolve("win"), "javafx\\."));
        assertEquals("[]", offenders(MAIN.resolve("linux"), "javafx\\."));
        assertEquals("[]", offenders(MAIN.resolve("mac"), "javafx\\."));
    }

    static String offenders(Path dir, String pattern) throws IOException {
        var regex = java.util.regex.Pattern.compile("^import (static )?(" + pattern + ")", java.util.regex.Pattern.MULTILINE);
        try (var files = Files.walk(dir)) {
            var hits = files.filter(f -> f.toString().endsWith(".java")).filter(f -> {
                try { return regex.matcher(Files.readString(f)).find(); } catch (IOException e) { throw new IllegalStateException(e); }
            }).map(f -> f.getFileName().toString()).sorted().toList();
            return hits.toString();
        }
    }
}
