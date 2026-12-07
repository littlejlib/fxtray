/// A system tray icon with a JavaFX menu; on Windows through FFM, with no java.awt.
module littlejlib.fxtray {
    requires transitive javafx.controls;
    requires static java.desktop;
    exports littlejlib.fxtray;
    exports littlejlib.fxtray.win;
    exports littlejlib.fxtray.linux;
    exports littlejlib.fxtray.mac;
}
