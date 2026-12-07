/// A system tray icon with a JavaFX menu, through FFM on Windows, Linux and macOS, with no java.awt.
module littlejlib.fxtray {
    requires transitive javafx.controls;
    exports littlejlib.fxtray;
    exports littlejlib.fxtray.win;
    exports littlejlib.fxtray.linux;
    exports littlejlib.fxtray.mac;
}
