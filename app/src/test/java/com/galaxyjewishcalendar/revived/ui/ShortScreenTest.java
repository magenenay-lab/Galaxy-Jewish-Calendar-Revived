package com.galaxyjewishcalendar.revived.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The month screen on a short screen (a small phone, or a large display size or font): the days keep a readable size and the page
 * below the top bar scrolls to the day's card; on an ordinary phone nothing scrolls and the grid fills the space.
 */
@RunWith(RobolectricTestRunner.class)
public class ShortScreenTest extends AppDriver {

    @Test @Config(qualifiers = "w360dp-h480dp")
    public void aShortScreenScrollsInsteadOfSquashingTheDays() {
        launch();
        int min = MonthGrid.minCellPx(activity);
        List<CellView> days = days();
        assertEquals("a five-week month", 35, days.size());
        for (CellView d : days) assertTrue("a day is " + d.getHeight() + " px, at least " + min, d.getHeight() >= min);

        ScrollView page = page();
        assertTrue("the page scrolls", page.canScrollVertically(1));
        View date = need("ה׳ בטבת תשפ״ז", true, 0);
        assertFalse("the day's card starts below the screen", seen(date));
        page.fullScroll(View.FOCUS_DOWN);
        idle();
        assertTrue("scrolling brings the card up", seen(date));
    }

    @Test @Config(qualifiers = "w360dp-h640dp", fontScale = 1.3f)
    public void aLargeFontKeepsTheDaysReadableToo() {
        launch();
        int min = MonthGrid.minCellPx(activity);
        assertTrue("the smallest day grows with the font", min > Math.round(35 * activity.getResources().getDisplayMetrics().density));
        for (CellView d : days()) assertTrue(d.getHeight() >= min);
    }

    @Test @Config(qualifiers = "w384dp-h832dp")
    public void anOrdinaryPhoneFitsWithoutScrolling() {
        launch();
        ScrollView page = page();
        assertFalse("nothing to scroll", page.canScrollVertically(1));
        assertTrue("the card is on the screen", seen(need("ה׳ בטבת תשפ״ז", true, 0)));
        int min = MonthGrid.minCellPx(activity);
        for (CellView d : days()) assertTrue("the grid takes the spare height", d.getHeight() > min);
    }

    private List<CellView> days() {
        List<CellView> out = new ArrayList<>();
        for (View v : screen()) if (v instanceof CellView) out.add((CellView) v);
        return out;
    }

    private ScrollView page() {
        ScrollView s = scrollIn(activity.getWindow().getDecorView());
        assertNotNull("the month screen has a scrolling page", s);
        return s;
    }

    private static ScrollView scrollIn(View v) {
        if (v instanceof ScrollView && v.isShown()) return (ScrollView) v;
        if (v instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                ScrollView s = scrollIn(((ViewGroup) v).getChildAt(i));
                if (s != null) return s;
            }
        }
        return null;
    }

    /** At least half of the view is on the screen. */
    private static boolean seen(View v) {
        Rect r = new Rect();
        return v.getGlobalVisibleRect(r) && r.height() * 2 >= v.getHeight();
    }
}
