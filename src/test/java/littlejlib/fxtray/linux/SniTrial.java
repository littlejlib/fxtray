package littlejlib.fxtray.linux;

import java.lang.foreign.*;
import java.lang.invoke.*;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

import static littlejlib.fxtray.linux.DBus.*;

/// The StatusNotifierItem protocol, end to end on a private session bus, no panel needed:
/// a stand-in watcher, the item under test, and a "panel" connection that reads the properties and
/// calls the methods. Prints PASS or FAIL per check; the exit code is the number of failures.
///     dbus-run-session -- java --enable-native-access=ALL-UNNAMED -cp target/classes:target/test-classes littlejlib.fxtray.linux.SniTrial
public final class SniTrial {

    static int failures;

    /// Runs every check; the number that failed.
    static int checks() throws Throwable {
        failures = 0;
        new SniTrial().run();
        return failures;
    }
    final BlockingQueue<String> watcherSaw = new LinkedBlockingQueue<>();
    final BlockingQueue<String> itemHeard = new LinkedBlockingQueue<>();
    volatile boolean watching = true;
    MemorySegment watcher;

    public static void main(String[] args) throws Throwable {
        checks();
        System.out.println(failures == 0 ? "ALL PASSED" : failures + " FAILED");
        System.exit(failures);
    }

    void run() throws Throwable {
        System.out.println("watcher before the item: " + startWatcher());
        var item = new Sni("trial", new SniListener() {
            @Override public void activate(int x, int y) { itemHeard.add("activate " + x + "," + y); }
            @Override public void menu(int x, int y) { itemHeard.add("menu " + x + "," + y); }
            @Override public void notificationClicked() { itemHeard.add("notification clicked"); }
        });
        check("Sni.available() sees the watcher", Sni.available());
        check("start registers", item.start(List.of(px(22, 0xFF112233), px(32, 0x80445566)), "hello"));
        check("watcher got RegisterStatusNotifierItem(" + item.busName() + ")", ("register " + item.busName()).equals(watcherSaw.poll(3, TimeUnit.SECONDS)));
        try (var a = Arena.ofConfined()) {
            var panel = Bus.open(a);
            var all = Panel.getAll(a, panel, item.busName());
            check("Id is trial", "trial".equals(all.get("Id")));
            check("Status is Active", "Active".equals(all.get("Status")));
            check("ItemIsMenu is false", Boolean.FALSE.equals(all.get("ItemIsMenu")));
            var pixmaps = (List<?>) all.get("IconPixmap");
            check("two pixmaps", pixmaps != null && pixmaps.size() == 2);
            var first = (List<?>) pixmaps.getFirst();
            var bytes = (byte[]) first.get(2);
            check("22x22, ARGB big-endian", first.get(0).equals(22) && bytes.length == 22 * 22 * 4 && bytes[0] == (byte) 0xFF && bytes[1] == 0x11 && bytes[3] == 0x33);
            check("tooltip text", ((List<?>) all.get("ToolTip")).get(3).equals("hello"));
            check("Get Status", "Active".equals(Panel.get(a, panel, item.busName(), "Status")));
            check("Get of an unknown property is an error", Panel.fails(() -> Panel.get(a, panel, item.busName(), "Nonsense")));
            check("Introspect names the interface", String.valueOf(Panel.introspect(a, panel, item.busName())).contains("org.kde.StatusNotifierItem"));
            Panel.method(a, panel, item.busName(), "ContextMenu", 30, 40);
            check("ContextMenu(30,40) reached the listener", "menu 30,40".equals(itemHeard.poll(2, TimeUnit.SECONDS)));
            Panel.method(a, panel, item.busName(), "Activate", 5, 6);
            check("Activate(5,6) reached the listener", "activate 5,6".equals(itemHeard.poll(2, TimeUnit.SECONDS)));
            item.icon(List.of(px(22, 0xFF00FF00)));
            check("new icon signalled", "signal NewIcon".equals(watcherSaw.poll(2, TimeUnit.SECONDS)));
            item.tooltip("bye");
            check("new tooltip signalled", "signal NewToolTip".equals(watcherSaw.poll(2, TimeUnit.SECONDS)));
            check("tooltip changed", ((List<?>) Panel.get(a, panel, item.busName(), "ToolTip")).get(3).equals("bye"));
            item.notification("Hi", "there", true);
            check("notification sent, quiet", "notify Hi suppress-sound=true".equals(watcherSaw.poll(3, TimeUnit.SECONDS)));
            check("its click reached the listener", "notification clicked".equals(itemHeard.poll(3, TimeUnit.SECONDS)));
            restartWatcher();
            check("registers again with a new watcher", ("register " + item.busName()).equals(watcherSaw.poll(3, TimeUnit.SECONDS)));
            item.remove();
            Thread.sleep(600);
            check("after remove the bus name is gone", !Bus.hasOwner(a, panel, item.busName()));
            Bus.shut(panel);
        }
        watching = false;
    }

    static Pixmap px(int size, int argb) {
        var p = new int[size * size];
        java.util.Arrays.fill(p, argb);
        return new Pixmap(size, p);
    }

    static void check(String what, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + what);
        if (!ok) failures++;
    }

    String startWatcher() throws Exception {
        var ready = new CompletableFuture<String>();
        var t = new Thread(() -> watch(ready), "watcher");
        t.setDaemon(true);
        t.start();
        return ready.get(5, TimeUnit.SECONDS);
    }

    void restartWatcher() throws Exception {
        watching = false;
        Thread.sleep(400);
        watching = true;
        startWatcher();
    }

    void watch(CompletableFuture<String> ready) {
        try (var a = Arena.ofConfined()) {
            var c = Bus.open(a);
            var owned = Bus.own(a, c, Sni.WATCHER) && Bus.own(a, c, Notices.NAME);
            var filter = MethodHandles.lookup().findVirtual(SniTrial.class, "watcherFilter", MethodType.methodType(int.class, MemorySegment.class, MemorySegment.class, MemorySegment.class));
            var stub = LINKER.upcallStub(filter.bindTo(this), FunctionDescriptor.of(I, P, P, P), a);
            var ok = (int) add_filter.invokeExact(c, stub, NULL, NULL);
            Bus.match(a, c, "type='signal',interface='" + Sni.ITEM + "'");
            watcher = c;
            ready.complete(owned ? "owns " + Sni.WATCHER : "could not own the watcher name");
            while (watching && (int) read_write_dispatch.invokeExact(c, 100) != 0) {}
            Bus.shut(c);
        } catch (Throwable t) { ready.complete("failed: " + t); }
    }

    int watcherFilter(MemorySegment c, MemorySegment message, MemorySegment data) {
        try (var a = Arena.ofConfined()) {
            var type = (int) message_get_type.invokeExact(message);
            var member = string((MemorySegment) message_get_member.invokeExact(message));
            if (type == SIGNAL && member != null && member.startsWith("New")) { watcherSaw.add("signal " + member); return HANDLED; }
            if (type == METHOD_CALL && "Notify".equals(member)) return notify(a, c, message);
            if (type != METHOD_CALL || !"RegisterStatusNotifierItem".equals(member)) return NOT_YET_HANDLED;
            watcherSaw.add("register " + new Msg(a).read(message).getFirst());
            Bus.send(c, (MemorySegment) new_method_return.invokeExact(message));
            return HANDLED;
        } catch (Throwable t) { return NOT_YET_HANDLED; }
    }

    /// The stand-in notification server: answers with id 7, then reports a click on it.
    int notify(Arena a, MemorySegment c, MemorySegment message) throws Throwable {
        var m = new Msg(a);
        var args = m.read(message);
        var hint = ((java.util.List<?>) ((java.util.List<?>) args.get(6)).getFirst());
        watcherSaw.add("notify " + args.get(3) + " " + hint.get(0) + "=" + hint.get(1));
        var reply = (MemorySegment) new_method_return.invokeExact(message);
        m.number(m.appending(reply), UINT32, 7);
        Bus.send(c, reply);
        var clicked = (MemorySegment) new_signal.invokeExact(a.allocateFrom(Notices.PATH), a.allocateFrom(Notices.NAME), a.allocateFrom("ActionInvoked"));
        var it = m.appending(clicked);
        m.number(it, UINT32, 7);
        m.string(it, "default");
        Bus.send(c, clicked);
        return HANDLED;
    }
}
