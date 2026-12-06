package littlejlib.fxtray.win;

import java.lang.foreign.*;

import org.junit.jupiter.api.Test;

import static java.lang.foreign.MemoryLayout.PathElement.groupElement;
import static java.lang.foreign.ValueLayout.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// Nid's hand-written offsets against a layout built field by field from shellapi.h.
class NidTest {

    static final StructLayout NOTIFYICONDATAW = MemoryLayout.structLayout(
        JAVA_INT.withName("cbSize"), MemoryLayout.paddingLayout(4),
        ADDRESS.withName("hWnd"),
        JAVA_INT.withName("uID"),
        JAVA_INT.withName("uFlags"),
        JAVA_INT.withName("uCallbackMessage"), MemoryLayout.paddingLayout(4),
        ADDRESS.withName("hIcon"),
        MemoryLayout.sequenceLayout(128, JAVA_CHAR).withName("szTip"),
        JAVA_INT.withName("dwState"),
        JAVA_INT.withName("dwStateMask"),
        MemoryLayout.sequenceLayout(256, JAVA_CHAR).withName("szInfo"),
        JAVA_INT.withName("uVersion"),
        MemoryLayout.sequenceLayout(64, JAVA_CHAR).withName("szInfoTitle"),
        JAVA_INT.withName("dwInfoFlags"),
        MemoryLayout.structLayout(JAVA_INT, JAVA_SHORT, JAVA_SHORT, MemoryLayout.sequenceLayout(8, JAVA_BYTE)).withName("guidItem"),
        ADDRESS.withName("hBalloonIcon"));

    static long at(String field) { return NOTIFYICONDATAW.byteOffset(groupElement(field)); }

    @Test void everyOffsetMatchesTheCDeclaration() {
        assertEquals(NOTIFYICONDATAW.byteSize(), Nid.SIZE);
        assertEquals(at("hWnd"), Nid.HWND);
        assertEquals(at("uID"), Nid.UID);
        assertEquals(at("uFlags"), Nid.FLAGS);
        assertEquals(at("uCallbackMessage"), Nid.CALLBACK);
        assertEquals(at("hIcon"), Nid.ICON);
        assertEquals(at("szTip"), Nid.TIP);
        assertEquals(at("dwState"), Nid.STATE);
        assertEquals(at("dwStateMask"), Nid.STATE_MASK);
        assertEquals(at("szInfo"), Nid.INFO);
        assertEquals(at("uVersion"), Nid.VERSION);
        assertEquals(at("szInfoTitle"), Nid.INFO_TITLE);
        assertEquals(at("dwInfoFlags"), Nid.INFO_FLAGS);
        assertEquals(at("guidItem"), Nid.GUID);
        assertEquals(at("hBalloonIcon"), Nid.BALLOON_ICON);
    }

    @Test void aLongTipIsCutWithAnEllipsisAndEndsInsideItsField() {
        try (var a = Arena.ofConfined()) {
            var s = a.allocate(Nid.SIZE);
            s.fill((byte) 0x7F);
            Nid.text(s, Nid.TIP, Nid.TIP_CHARS, "x".repeat(300));
            var tip = s.getString(Nid.TIP, java.nio.charset.StandardCharsets.UTF_16LE);
            assertEquals(127, tip.length());
            assertEquals('…', tip.charAt(126));
            assertEquals(0x7F7F, s.get(JAVA_SHORT, Nid.STATE) & 0xFFFF);
        }
    }
}
