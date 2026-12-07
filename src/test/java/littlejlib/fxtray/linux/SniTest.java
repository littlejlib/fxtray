package littlejlib.fxtray.linux;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// SniTrial's protocol checks as a test, on Linux with a session bus (CI runs it under dbus-run-session).
@EnabledOnOs(OS.LINUX)
@EnabledIfEnvironmentVariable(named = "DBUS_SESSION_BUS_ADDRESS", matches = ".+")
class SniTest {

    @Test void theWholeProtocolOnAPrivateBus() throws Throwable {
        assertEquals(0, SniTrial.checks());
    }
}
