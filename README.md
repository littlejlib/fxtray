# fxtray

A system tray icon for JavaFX apps whose menu is drawn by JavaFX, done through FFM on Windows, Linux and macOS, with no `java.awt` at all.

- The menu is a JavaFX window: the app's icon, name and colour in a header with a live status line, proper Unicode, and keys instead of mnemonics. Up and Down move, Enter or F2 runs, Esc closes. No letter or digit ever acts, so a keystroke meant for another window cannot fire a row.
- It opens against the icon, beside the taskbar, on whichever edge the taskbar is, and inside that monitor's work area.
- It opens from the keyboard: Win+B, the arrows to the icon, then Enter, Space or the menu key. Esc returns the keyboard to the notification area.
- The icon is drawn by the app at the exact pixel size the taskbar wants, for its light or dark theme, and drawn again when the DPI or theme changes. It is added again when Explorer restarts, and removed when the app ends.
- A balloon's click is reported as that balloon's click, and a balloon can be silent for an app that plays its own sound.

## Use

```xml
<dependency>
    <groupId>io.github.littlejlib</groupId>
    <artifactId>littlejlib-fxtray</artifactId>
    <version>0.1-SNAPSHOT</version>
</dependency>
```

JavaFX 25 or later is the app's own dependency. On the classpath, run with `--enable-native-access=ALL-UNNAMED`. The jar is also the module `littlejlib.fxtray` (`requires littlejlib.fxtray;`, which brings `javafx.controls` along); a modular app runs with `--enable-native-access=littlejlib.fxtray`.

```java
import static littlejlib.fxtray.FxTray.item;

var tray = FxTray.of("myapp")
    .icon((size, theme) -> Icons.draw(size, theme))
    .color("#2e6da8")
    .tooltip(() -> "myapp: 3 jobs")
    .status(() -> "3 jobs running")
    .items(() -> List.of(
        item("Open myapp", this::show),
        item("Check for updates", this::update),
        new SeparatorMenuItem(),
        item("Exit", this::exit)))
    .onClick(this::show);
tray.install();
```

`install()` runs on the JavaFX thread. It returns false when the desktop has no tray, which should never stop the app. It also turns JavaFX's implicit exit off, because with a tray, closing the last window must not end the app; quit with `tray.remove()` and `Platform.exit()`.

- `refresh()` draws the icon again and sets the tooltip again after the app's state changes.
- `balloon(title, text, quiet, onClick)` shows a notification from the icon.
- `enterRuns(false)` leaves F2 as the only key that runs a row, for an app whose menu must never act on a stray Enter.

The drawer is called with the exact size, 16 px at 100 % and 20 px at 125 %. If it returns the same `Image` object for the same state, the icon handle already made is reused, so animation frames cost nothing the second time.

## Also in the box

- `FxImages.windowIcon(image)` and `FxImages.windowIcons(drawer)`: window icons that Windows really shows. JavaFX silently ignores a drawn (writable) image as a Stage icon on Windows. Going through PNG in memory fixes that, with the small `Png` writer instead of `javax.imageio`.
- `Open.file(path)` and `Open.uri(uri)`: the desktop's own app for a file, folder or link, in place of `java.awt.Desktop`.

## Platforms

- **Windows 10 and 11**: native, through `Shell_NotifyIconW` with `NOTIFYICON_VERSION_4`, on a daemon thread of its own that owns a hidden window and its message loop. The icon is uID 1 with no GUID, so Windows keeps each app's own choice to show its icon on the taskbar. The native layer (`littlejlib.fxtray.win`) has no JavaFX in it.
- **Linux**: native, a StatusNotifierItem on the D-Bus session bus through libdbus (KDE, XFCE, waybar, and GNOME with the AppIndicator extension). Clicks come as Activate and ContextMenu, with the menu opened at the point the panel gives. Balloons are desktop notifications (`org.freedesktop.Notifications`, silent on request), and a click on one is reported. It registers again whenever the panel's watcher restarts. The native layer (`littlejlib.fxtray.linux`) has no JavaFX in it. A desktop with no StatusNotifierWatcher (an old X11-only tray) has no tray: `install()` returns false.
- **macOS**: native, an NSStatusItem through the Objective-C runtime (`objc_msgSend` over FFM, a runtime-made class whose action method is an FFM upcall). The icon is drawn at 36 px for the 18-point Retina item, for the menu bar's light or dark, and the menu opens below the bar against the item. A balloon is a notification through osascript; its click is not reported. The native layer (`littlejlib.fxtray.mac`) has no JavaFX in it.

Apache License 2.0.
