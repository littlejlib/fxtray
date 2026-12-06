package littlejlib.fxtray;

import javafx.scene.image.Image;

/// Draws the tray icon at exactly `size` pixels for the taskbar's theme. Called on the JavaFX
/// thread, again whenever the size or the theme changes. Returning the same Image object for the
/// same state lets the tray reuse the icon it already made (animation frames cost nothing twice).
@FunctionalInterface
public interface IconDrawer {
    Image draw(int size, Theme taskbar);
}
