package com.galaxyjewishcalendar.revived.ui;

import android.content.Context;
import android.graphics.Typeface;
import com.galaxyjewishcalendar.revived.R;

/**
 * The display face: Frank Ruhl Libre (SIL Open Font License, docs/licenses), the classic Hebrew book letter of a printed luach. It is
 * used only where text is large: the dates in the month grid, the month and year titles and the date on the bottom card. Everything
 * else keeps the system font, which follows the user's accessibility settings.
 */
public final class Fonts {
    private Fonts() {}

    private static Typeface display, displayBold;

    /** Loads the bundled faces once; a phone that cannot read them falls back to the system serif. */
    public static void init(Context c) {
        if (display != null) return;
        try {
            display = c.getResources().getFont(R.font.frank_ruhl_medium);
            displayBold = c.getResources().getFont(R.font.frank_ruhl_bold);
        } catch (RuntimeException e) {
            display = null;
            displayBold = null;
        }
        if (display == null) display = Typeface.create("serif", Typeface.NORMAL);
        if (displayBold == null) displayBold = Typeface.create("serif", Typeface.BOLD);
    }

    public static Typeface display(Context c) { init(c); return display; }

    public static Typeface displayBold(Context c) { init(c); return displayBold; }
}
