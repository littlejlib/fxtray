package littlejlib.fxtray.linux;

import java.io.IOException;
import java.lang.foreign.*;
import java.lang.invoke.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static littlejlib.fxtray.linux.DBus.*;

/// A tray icon on Linux: a StatusNotifierItem on the D-Bus session bus through libdbus, no java.awt.
/// One daemon thread owns a private connection, answers the panel (properties, Activate, ContextMenu)
/// and signals new icons and tooltips; it registers again whenever a StatusNotifierWatcher appears.
public final class Sni {

    static final String WATCHER = "org.kde.StatusNotifierWatcher", ITEM = "org.kde.StatusNotifierItem", PATH = "/StatusNotifierItem";
    static final List<String> PROPERTIES = List.of("Category", "Id", "Title", "Status", "WindowId", "IconName", "IconPixmap",
        "OverlayIconName", "AttentionIconName", "ToolTip", "ItemIsMenu");
    static final AtomicInteger COUNT = new AtomicInteger();
    static final MethodHandle FILTER;
    static {
        try {
            FILTER = MethodHandles.lookup().findVirtual(Sni.class, "filter",
                MethodType.methodType(int.class, MemorySegment.class, MemorySegment.class, MemorySegment.class));
        } catch (ReflectiveOperationException e) { throw new ExceptionInInitializerError(e); }
    }

    final String id, name;
    final SniListener listener;
    final Queue<Runnable> tasks = new ConcurrentLinkedQueue<>();
    volatile boolean running;
    volatile int notice;
    MemorySegment conn;
    List<Pixmap> icon;
    String tip;

    public Sni(String id, SniListener listener) {
        this.id = id;
        this.listener = listener;
        name = ITEM + "-" + ProcessHandle.current().pid() + "-" + COUNT.incrementAndGet();
    }

    /// Whether this desktop shows StatusNotifierItems: libdbus loads and a watcher is on the session bus.
    public static boolean available() {
        try (var a = Arena.ofConfined()) {
            var c = Bus.open(a);
            try { return Bus.hasOwner(a, c, WATCHER); } finally { Bus.shut(c); }
        } catch (Throwable t) { return false; }
    }

    /// Starts the item's thread and registers it; false when there is no bus or no watcher.
    public boolean start(List<Pixmap> first, String tooltip) {
        icon = first;
        tip = tooltip;
        var ready = new CompletableFuture<Boolean>();
        var thread = new Thread(() -> run(ready), "fxtray-sni-" + COUNT.get());
        thread.setDaemon(true);
        thread.start();
        try { return ready.get(5, TimeUnit.SECONDS); } catch (Exception e) { return false; }
    }

    public void icon(List<Pixmap> pixmaps) { tasks.add(() -> { icon = pixmaps; signal("NewIcon"); }); }

    public void tooltip(String text) { tasks.add(() -> { tip = text; signal("NewToolTip"); }); }

    /// A desktop notification; a click on it calls the listener's notificationClicked.
    public void notification(String title, String text, boolean quiet) {
        tasks.add(() -> {
            try { notice = Notices.send(conn, id, title, text, quiet); } catch (Throwable t) { report(t); }
        });
    }

    /// Ends the item: the connection closes, the bus drops its name, the panel removes the icon.
    public void remove() { running = false; }

    public String busName() { return name; }

    void run(CompletableFuture<Boolean> ready) {
        try (var a = Arena.ofConfined()) {
            conn = Bus.open(a);
            if (!Bus.own(a, conn, name)) throw new IllegalStateException("could not own " + name);
            var stub = LINKER.upcallStub(FILTER.bindTo(this), FunctionDescriptor.of(I, P, P, P), a);
            Msg.check((int) add_filter.invokeExact(conn, stub, NULL, NULL));
            Bus.match(a, conn, "type='signal',sender='org.freedesktop.DBus',interface='org.freedesktop.DBus',member='NameOwnerChanged',arg0='" + WATCHER + "'");
            Bus.match(a, conn, "type='signal',interface='" + Notices.NAME + "',member='ActionInvoked'");
            running = true;
            ready.complete(register());
            while (running && (int) read_write_dispatch.invokeExact(conn, 200) != 0) for (Runnable r; (r = tasks.poll()) != null; ) r.run();
        } catch (Throwable t) {
            ready.complete(false);
            report(t);
        } finally {
            running = false;
            if (conn != null) Bus.shut(conn);
        }
    }

    boolean register() throws Throwable {
        try (var a = Arena.ofConfined()) {
            if (!Bus.hasOwner(a, conn, WATCHER)) return false;
            var call = Bus.call(a, WATCHER, "/StatusNotifierWatcher", WATCHER, "RegisterStatusNotifierItem");
            new Msg(a).string(new Msg(a).appending(call), name);
            Bus.send(conn, call);
            return true;
        }
    }

    void signal(String member) {
        try (var a = Arena.ofConfined()) {
            var s = (MemorySegment) new_signal.invokeExact(a.allocateFrom(PATH), a.allocateFrom(ITEM), a.allocateFrom(member));
            Bus.send(conn, s);
        } catch (Throwable t) { report(t); }
    }

    int filter(MemorySegment c, MemorySegment message, MemorySegment data) {
        try (var a = Arena.ofConfined()) {
            var type = (int) message_get_type.invokeExact(message);
            var member = string((MemorySegment) message_get_member.invokeExact(message));
            if (type == SIGNAL && "NameOwnerChanged".equals(member)) {
                var args = new Msg(a).read(message);
                if (args.size() == 3 && WATCHER.equals(args.get(0)) && !"".equals(args.get(2))) register();
                return NOT_YET_HANDLED;
            }
            if (type == SIGNAL && "ActionInvoked".equals(member)) {
                var args = new Msg(a).read(message);
                if (notice != 0 && args.size() == 2 && args.get(0) instanceof Integer n && n == notice) listener.notificationClicked();
                return NOT_YET_HANDLED;
            }
            if (type != METHOD_CALL || !PATH.equals(string((MemorySegment) message_get_path.invokeExact(message)))) return NOT_YET_HANDLED;
            return SniAnswers.answer(this, a, message, member);
        } catch (Throwable t) {
            report(t);
            return NOT_YET_HANDLED;
        }
    }

    static String introspection() {
        try (var in = Sni.class.getResourceAsStream("sni.xml")) { return new String(in.readAllBytes(), StandardCharsets.UTF_8); }
        catch (IOException | NullPointerException e) { return ""; }
    }

    static void report(Throwable t) {
        System.err.println("[fxtray] " + t);
        t.printStackTrace();
    }
}
