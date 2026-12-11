package com.galaxyjewishcalendar.revived.ui;

import android.content.Context;
import android.content.res.Configuration;

/**
 * Colours of the design, in a light and a dark set that follow the phone's setting. {@link #apply} picks the set before any screen is
 * built (the activity is rebuilt when the phone switches), so screens read the fields as plain values. The palette comes from the
 * brand: the shield's teal for everything interactive, its charcoal for text, and a quiet gold for holidays and the brand line.
 */
public final class Colors {
    private Colors() {}

    // surfaces and text: page, title bar, card or sheet, a block raised inside a card
    public static int BG, BAR, CARD, RAISED, DIVIDER, TEXT, GRAY, MUTED, DISABLED_TEXT, HINT, FIELD_EDGE;
    // interactive and selection
    public static int ACCENT, ON_ACCENT, SELECTED, TODAY, RING_SELECTED, RING_TODAY, RING_BOTH, SUB_SELECTED, LINE, STRIPE;
    // the month grid
    public static int FRIDAY, SATURDAY, FRIDAY_HEADER, SATURDAY_HEADER, OUT_OF_MONTH, OUT_SUB;
    // small surfaces and states
    public static int RIPPLE, SCRIM, HANDLE, BUTTON_QUIET, SNACK, SNACK_TEXT, SNACK_ACTION, HAIRLINE, GOLD, PLATE;
    private static boolean dark;

    static { apply(true); }

    /** True while the dark set is in use. */
    public static boolean dark() { return dark; }

    /** Picks the set for the phone's current light or dark setting. */
    public static void apply(Context c) {
        int night = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        apply(night == Configuration.UI_MODE_NIGHT_YES);
    }

    /** Picks the set for the in-app appearance choice: 1 forces light, 2 forces dark, anything else follows the phone. */
    public static void apply(Context c, int mode) {
        if (mode == 1) apply(false);
        else if (mode == 2) apply(true);
        else apply(c);
    }

    public static void apply(boolean darkTheme) {
        dark = darkTheme;
        if (darkTheme) {
            BG = 0xFF0F1417; BAR = 0xFF1B252B; CARD = 0xFF182026; RAISED = 0xFF232E35; DIVIDER = 0xFF29333A; FIELD_EDGE = 0xFF5B6870;
            TEXT = 0xFFF1F4F6; GRAY = 0xFFA4AFB6; MUTED = 0xFFC4CCD2; DISABLED_TEXT = 0xFFA9B3BA; HINT = 0xFF85929A;
            ACCENT = 0xFF62BCDA; ON_ACCENT = 0xFF06242F; SELECTED = 0xFF1C4A5B; TODAY = 0xFF1A3039;
            RING_SELECTED = 0xFF62BCDA; RING_TODAY = 0xFF3F91AD; RING_BOTH = 0xFFD8B66F; SUB_SELECTED = 0xFFCDEBF4; LINE = 0xFFA3D6E8; STRIPE = 0xFF62BCDA;
            FRIDAY = 0xFF62BCDA; SATURDAY = 0xFFF28B7C; FRIDAY_HEADER = 0xFF62BCDA; SATURDAY_HEADER = 0xFFF28B7C;
            OUT_OF_MONTH = 0xFF65727A; OUT_SUB = 0xFF5D6870;
            RIPPLE = 0x33FFFFFF; SCRIM = 0x8C000000; HANDLE = 0xFF46525A; BUTTON_QUIET = 0xFF25313A;
            SNACK = 0xFF2B373F; SNACK_TEXT = 0xFFF1F4F6; SNACK_ACTION = 0xFF8FD3EA; HAIRLINE = 0x1FFFFFFF; GOLD = 0xFFD8B66F; PLATE = 0xFFFFFFFF;
            Widgets.DANGER = 0xFFFF8A80; Widgets.ERROR = 0xFFFFB4AB; Widgets.EDGE = 0xFF3A464E;
        } else {
            BG = 0xFFF2F4F6; BAR = 0xFFFFFFFF; CARD = 0xFFFFFFFF; RAISED = 0xFFEFF3F5; DIVIDER = 0xFFE3E7EB; FIELD_EDGE = 0xFF9AA5AD;
            TEXT = 0xFF1B2328; GRAY = 0xFF5B6770; MUTED = 0xFF46525B; DISABLED_TEXT = 0xFF66727B; HINT = 0xFF87939B;
            ACCENT = 0xFF1A7C9B; ON_ACCENT = 0xFFFFFFFF; SELECTED = 0xFFD9EEF5; TODAY = 0xFFEDF6F9;
            RING_SELECTED = 0xFF1A7C9B; RING_TODAY = 0xFF7CBFD5; RING_BOTH = 0xFFB08A3E; SUB_SELECTED = 0xFF145E76; LINE = 0xFF1A7C9B; STRIPE = 0xFF1A7C9B;
            FRIDAY = 0xFF1A7C9B; SATURDAY = 0xFFB0372B; FRIDAY_HEADER = 0xFF1A7C9B; SATURDAY_HEADER = 0xFFB0372B;
            OUT_OF_MONTH = 0xFFA6B0B7; OUT_SUB = 0xFFB4BCC2;
            RIPPLE = 0x1F000000; SCRIM = 0x66000000; HANDLE = 0xFFC9D0D6; BUTTON_QUIET = 0xFFE9EEF1;
            SNACK = 0xFF24313A; SNACK_TEXT = 0xFFF1F4F6; SNACK_ACTION = 0xFF8FD3EA; HAIRLINE = 0x14000000; GOLD = 0xFF9A7432; PLATE = 0xFFFFFFFF;
            Widgets.DANGER = 0xFFB3261E; Widgets.ERROR = 0xFFB3261E; Widgets.EDGE = 0xFFCED5DB;
        }
    }

    /** Day number colour by kind ("hol", "fast", "erev", "rc"): gold for holidays, lavender for Rosh Chodesh, slate for fasts. */
    public static int kindStrong(String kind) {
        switch (kind) {
            case "hol": return dark ? 0xFFE3BE6F : 0xFF9A6B14;
            case "erev": return dark ? 0xFFEBD39F : 0xFFA9823A;
            case "fast": return dark ? 0xFFAEBDCE : 0xFF52677D;
            case "rc": return dark ? 0xFFBCA9E8 : 0xFF6A4FA3;
            default: return TEXT;
        }
    }

    /** The same colours for holiday names (a touch softer on the dark cell, a touch deeper on the light one, for contrast). */
    public static int kindTint(String kind) {
        switch (kind) {
            case "hol": return dark ? 0xFFEDD08F : 0xFF86600F;
            case "erev": return dark ? 0xFFF2E0B8 : 0xFF8F6C2B;
            case "fast": return dark ? 0xFFC6D1DD : 0xFF4A5E72;
            case "rc": return dark ? 0xFFD0C3F1 : 0xFF5E4596;
            default: return dark ? 0xFFEDD08F : 0xFF86600F;
        }
    }

    /** The marker colour of a time of day on the times card ("sun", "mid", "set", "night", "night2", "dark"). */
    public static int zmanDot(String kind) {
        switch (kind) {
            case "sun": return dark ? 0xFFF2BE4E : 0xFFC08410;
            case "mid": return dark ? 0xFF8ED0E8 : 0xFF2389AC;
            case "set": return dark ? 0xFFEE8458 : 0xFFC4512A;
            case "night": return dark ? 0xFFB69AE0 : 0xFF6E52A6;
            case "night2": return dark ? 0xFF9C80CC : 0xFF5D4592;
            case "dark": return dark ? 0xFF8A97A0 : 0xFF6B7780;
            default: return Widgets.EDGE;
        }
    }

    /** The soft row tint behind the same times (the marker colour at low opacity; "dark" is the night shade). */
    public static int zmanTint(String kind) {
        switch (kind) {
            case "sun": case "mid": case "set": case "night": case "night2":
                return (zmanDot(kind) & 0x00FFFFFF) | ((dark ? 0x21 : 0x1A) << 24);
            case "dark": return dark ? 0x61000000 : 0x0F000000;
            default: return 0x00000000;
        }
    }
}
