package littlejlib.fxtray.win;

/// The screen edge the taskbar sits on, in the order of Windows' ABE_ values. UNKNOWN where the
/// platform does not say (the java.awt fallback): the menu then opens at the point.
public enum Edge {
    LEFT, TOP, RIGHT, BOTTOM, UNKNOWN;

    static Edge of(int abe) { return abe >= 0 && abe < 4 ? values()[abe] : UNKNOWN; }
}
