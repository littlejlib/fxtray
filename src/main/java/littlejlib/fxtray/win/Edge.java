package littlejlib.fxtray.win;

/// The screen edge the taskbar sits on, in the order of Windows' ABE_ values. UNKNOWN where the
/// platform does not say (a Linux panel gives only a point): the menu then opens at that point.
public enum Edge {
    LEFT, TOP, RIGHT, BOTTOM, UNKNOWN;

    static Edge of(int abe) { return abe >= 0 && abe < 4 ? values()[abe] : UNKNOWN; }
}
