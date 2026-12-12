package com.galaxyjewishcalendar.revived.ui;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.galaxyjewishcalendar.revived.Prefs;
import com.galaxyjewishcalendar.revived.R;
import com.galaxyjewishcalendar.revived.Today;
import com.galaxyjewishcalendar.revived.calendar.MonthModel;
import com.galaxyjewishcalendar.revived.calendar.ShabbatLine;
import com.galaxyjewishcalendar.revived.zmanim.MomentTimes;
import com.kosherjava.zmanim.util.GeoLocation;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

/**
 * Settings: calendar display, holiday names, candle lighting minutes. Changes apply at once. Options that cannot work on a
 * small screen are hidden with a short caption in their place (the saved choice is never overwritten).
 */
public final class SettingsScreen extends LinearLayout {
    private final Context ctx;
    private final Prefs prefs;
    private final LinearLayout column;
    private Runnable onBack, onChange, onReminders;
    private java.util.function.Supplier<String> remindersSummary = () -> "";
    private int tier = Tier.A;
    private MonthModel.Mode mode = MonthModel.Mode.HEBREW;
    private GeoLocation place;
    private LocalDate selected = Today.date();
    private LocalDate previewDay = selected; // the day marked as selected in the preview (it only lives in the preview)
    // what each switch and option showed before the last rebuild: a rebuilt control starts from that and eases to its new state
    private final java.util.Map<String, Boolean> shown = new java.util.HashMap<>();
    private LinearLayout previewStrip;
    private CellView[] previewViews;
    private CellStyle previewStyle;
    private boolean previewTwoLines;

    public SettingsScreen(Context c, Prefs prefs) {
        super(c);
        ctx = c;
        this.prefs = prefs;
        setOrientation(VERTICAL);
        setBackgroundColor(Colors.BG);

        TopBar bar = new TopBar(c, R.drawable.ic_chev_right, "חזרה", () -> { if (onBack != null) onBack.run(); }, true);
        bar.setTitle("הגדרות");
        addView(bar, TopBar.size(c));

        ScrollView scroll = new ScrollView(c);
        scroll.setVerticalScrollBarEnabled(false);
        addView(scroll, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        column = new LinearLayout(c);
        column.setOrientation(VERTICAL);
        column.setPadding(Ui.dpi(c, 12), Ui.dpi(c, 12), Ui.dpi(c, 12), Ui.dpi(c, 32));
        scroll.addView(column, new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
    }

    public void setOnBack(Runnable r) { onBack = r; }

    public void setOnChange(Runnable r) { onChange = r; }

    /** Draw again (something shown here changed elsewhere, like the reminders summary). */
    public void rebuild() { build(); }

    /** The row that opens the time-of-day reminders; {@code summary} is its second line (read each time the screen is built). */
    public void setReminders(Runnable open, java.util.function.Supplier<String> summary) { onReminders = open; remindersSummary = summary; }

    /** The row that checks for a new version; {@code status} is its second line (read each time the screen is built). */

    /** Rebuild for the current screen tier and calendar mode (the other-date switch names the other calendar). */
    public void show(int tier, MonthModel.Mode mode, GeoLocation place, LocalDate selected) {
        this.selected = selected;
        this.previewDay = selected;
        this.tier = tier;
        this.mode = mode;
        this.place = place;
        shown.clear(); // opening the screen never animates
        build();
    }

    private void changed() {
        android.graphics.Bitmap old = previewStrip == null ? null : Motion.snapshot(previewStrip); // the preview cross-fades to its new look
        if (onChange != null) onChange.run();
        build();
        // The old picture fades out over the new, fully drawn week: what did not change is the same colour under and over it, so it
        // stays steady; only what changed fades (fading the new week in as well made everything dip halfway).
        if (old != null) Motion.ghost(previewStrip, old, 0, Motion.PREVIEW, true, null);
    }

    /**
     * Show another day as selected. Within the same week the cells stay and only the selection eases, as it does in the calendar grid;
     * another week is drawn again and fades in over the old one.
     */
    private void movePreview(LocalDate d) {
        if (d.equals(previewDay)) return;
        boolean sameWeek = false;
        for (CellView v : previewViews) if (v.cell().date.equals(d)) sameWeek = true;
        if (!sameWeek) {
            android.graphics.Bitmap old = Motion.snapshot(previewStrip);
            previewDay = d;
            build();
            Motion.ghost(previewStrip, old, 0, Motion.PREVIEW, true, null);
            return;
        }
        previewDay = d;
        List<MonthModel.Cell> week = previewWeek();
        for (int c = 0; c < 7; c++) previewViews[c].bind(week.get(c), previewStyle, previewTwoLines);
    }

    /** The seven cells of the week of the preview day, drawn as the month shows them. */
    private List<MonthModel.Cell> previewWeek() {
        MonthModel model = MonthModel.build(mode, MonthModel.monthStart(mode, previewDay), previewDay, Today.date());
        int row = 0;
        for (int i = 0; i < model.cells.size(); i++) if (model.cells.get(i).date.equals(previewDay)) row = i / 7;
        return model.cells.subList(row * 7, row * 7 + 7);
    }

    private void heading(String s) {
        TextView t = Widgets.text(ctx, 14, Colors.ACCENT, Typeface.create("sans-serif-medium", Typeface.BOLD));
        t.setText(s);
        Ui.heading(t);
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        lp.setMargins(Ui.dpi(ctx, 4), Ui.dpi(ctx, 16), Ui.dpi(ctx, 4), Ui.dpi(ctx, 8));
        column.addView(t, lp);
    }

    private LinearLayout card() {
        LinearLayout l = Widgets.card(ctx, 16);
        column.addView(l, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        return l;
    }

    /** A real week of day cells drawn with the current choices, so every change shows at once. */
    private void preview() {
        heading("תצוגה מקדימה");
        LinearLayout card = card();
        List<MonthModel.Cell> week = previewWeek();
        CellStyle style = new CellStyle(tier, prefs.showOtherDate(), prefs.holidayStyle(), Tier.nudgeDp(76f));
        LinearLayout strip = new LinearLayout(ctx);
        strip.setPadding(Ui.dpi(ctx, 8), Ui.dpi(ctx, 8), Ui.dpi(ctx, 8), Ui.dpi(ctx, 8));
        float maxWidth = (ctx.getResources().getDisplayMetrics().widthPixels - Ui.dpi(ctx, 24 + 16 + 18)) / 7f - Ui.dpi(ctx, 2);
        boolean two = false;
        CellView[] views = new CellView[7];
        for (int c = 0; c < 7; c++) {
            views[c] = new CellView(ctx);
            views[c].setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            MonthModel.Cell cell = week.get(c);
            if (!cell.label.isEmpty() && views[c].measureLabel(cell.label) > maxWidth) two = true;
        }
        for (int c = 0; c < 7; c++) {
            MonthModel.Cell shown = week.get(c);
            views[c].bind(shown, style, two);
            views[c].setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            views[c].setClickable(true);
            views[c].setOnClickListener(v -> movePreview(shown.date)); // see how this day looks when it is selected
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dpi(ctx, 76), 1);
            lp.setMargins(Ui.dpi(ctx, 1.5f), 0, Ui.dpi(ctx, 1.5f), 0);
            strip.addView(views[c], lp); // first child is Sunday, at the right
        }
        previewStrip = strip;
        previewViews = views;
        previewStyle = style;
        previewTwoLines = two;
        strip.setContentDescription("תצוגה מקדימה של שבוע בלוח לפי ההגדרות");
        strip.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        card.addView(strip);
        // the explanation on the right, the "today" button on the left, side by side
        LinearLayout foot = new LinearLayout(ctx);
        foot.setGravity(Gravity.CENTER_VERTICAL);
        foot.setPadding(Ui.dpi(ctx, 16), 0, Ui.dpi(ctx, 16), Ui.dpi(ctx, 8)); // left: the button keeps off the card edge
        TextView cap = caption("כך ייראה השבוע, לפי ההגדרות שלמטה. לחצו על יום כדי לראות איך הוא נראה כשהוא נבחר");
        foot.addView(cap, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        TextView today = Widgets.outline(ctx, "היום", Colors.TEXT, 44);
        today.setContentDescription("הצג את היום הנוכחי בתצוגה המקדימה");
        today.setOnClickListener(v -> movePreview(Today.date()));
        today.setPadding(Ui.dpi(ctx, 24), 0, Ui.dpi(ctx, 24), 0);
        foot.addView(today, new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, Ui.dpi(ctx, 44)));
        card.addView(foot);
    }

    /** The coming Friday's candle time with the minutes chosen below. */
    private View candleLine() {
        LocalDate f = Today.date();
        while (f.getDayOfWeek() != DayOfWeek.FRIDAY) f = f.plusDays(1);
        ShabbatLine.Moment mo = ShabbatLine.of(f.getYear(), f.getMonthValue(), f.getDayOfMonth());
        String time = mo == null || place == null ? "" : MomentTimes.time(mo, f, place, prefs.candleMinutes());
        if (time.isEmpty()) return new View(ctx);
        TextView t = Widgets.text(ctx, 16, Colors.LINE, Typeface.create("sans-serif-medium", Typeface.BOLD));
        t.setText("בשישי הקרוב (" + f.getDayOfMonth() + "/" + f.getMonthValue() + "): " + mo.label + " ‎" + time);
        t.setPadding(Ui.dpi(ctx, 16), Ui.dpi(ctx, 2), Ui.dpi(ctx, 16), Ui.dpi(ctx, 10));
        return t;
    }

    private void build() {
        boolean opening = shown.isEmpty(); // the first build after show() has nothing to ease from
        column.removeAllViews();
        preview();

        heading("מראה");
        LinearLayout look = card();
        LinearLayout theme = group(look, "בהירות", "בהיר, כהה, או לפי הגדרת הטלפון");
        int tm = prefs.themeMode();
        theme.addView(radio("theme:auto", "אוטומטי", "לפי מצב התצוגה של הטלפון", tm == Prefs.THEME_AUTO, () -> setTheme(Prefs.THEME_AUTO)));
        theme.addView(radio("theme:light", "בהיר", "רקע בהיר תמיד", tm == Prefs.THEME_LIGHT, () -> setTheme(Prefs.THEME_LIGHT)));
        theme.addView(radio("theme:dark", "כהה", "רקע כהה תמיד, נוח לעיניים בחושך", tm == Prefs.THEME_DARK, () -> setTheme(Prefs.THEME_DARK)));

        heading("תצוגת הלוח");
        LinearLayout card = card();

        if (tier != Tier.D) {
            String other = mode == MonthModel.Mode.HEBREW ? "הצג גם את התאריך הלועזי" : "הצג גם את התאריך העברי";
            card.addView(switchRow("other", other, "מופיע בקטן בתוך כל יום", prefs.showOtherDate(), () -> {
                prefs.setShowOtherDate(!prefs.showOtherDate());
                changed();
            }));
        } else {
            card.addView(caption("במסך בגודל הזה לא נכנסים התאריך הנוסף ושמות החגים. אפשר להשתמש בנקודה או להסתיר."));
        }

        card.addView(Widgets.divider(ctx));
        LinearLayout hol = group(card, "שמות חגים בלוח", null);
        String style = prefs.holidayStyle();
        boolean small = tier == Tier.C || tier == Tier.D;
        if (small && style.equals(Prefs.HOL_NAME)) style = Prefs.HOL_DOT; // shown as "dot" here; the saved choice stays "name"
        hol.addView(radio("hol:none", "לא להציג", "את שם החג תראה למטה כשתלחץ על היום", style.equals(Prefs.HOL_NONE), () -> { prefs.setHolidayStyle(Prefs.HOL_NONE); changed(); }));
        hol.addView(radio("hol:dot", "נקודה", "נקודה קטנה בתוך היום. את השם תראה למטה", style.equals(Prefs.HOL_DOT), () -> { prefs.setHolidayStyle(Prefs.HOL_DOT); changed(); }));
        if (!small) hol.addView(radio("hol:name", "שם החג", "השם כתוב בתוך היום", style.equals(Prefs.HOL_NAME), () -> { prefs.setHolidayStyle(Prefs.HOL_NAME); changed(); }));
        else if (tier == Tier.C) hol.addView(caption("שמות מלאים של חגים לא נכנסים במסך בגודל הזה, ולכן מוצגת נקודה."));

        card.addView(Widgets.divider(ctx));
        LinearLayout candle = group(card, "הדלקת נרות בערב שבת", "כמה דקות לפני השקיעה");
        candle.addView(candleLine());
        int cur = prefs.candleMinutes();
        boolean custom = prefs.candleCustom();
        int[] presets = {18, 20, 22, 30, 40};
        String[] help = {"ברירת מחדל", "נהוג בתל אביב", "כמו בלוחות מודפסים רבים", "נהוג בחיפה", "נהוג בירושלים"};
        for (int i = 0; i < presets.length; i++) {
            final int m = presets[i];
            candle.addView(radio("candle:" + m, m + " דקות", help[i], !custom && cur == m, () -> { prefs.setCandle(m, false); changed(); }));
        }
        candle.addView(radio("candle:custom", "מותאם אישית (" + Prefs.CANDLE_MIN + "–" + Prefs.CANDLE_MAX + ")", custom ? cur + " דקות לפני השקיעה" : "קבע את מספר הדקות בעצמך",
                custom, () -> { prefs.setCandle(cur, true); changed(); }));
        if (custom) {
            View st = stepper(cur);
            Boolean was = shown.put("stepper", true);
            if (was == null && !opening && Motion.enabled(ctx)) { // the stepper unfolds when "custom" is picked
                st.setAlpha(0f);
                st.setTranslationY(-Ui.dp(ctx, 10));
                st.animate().alpha(1f).translationY(0f).setDuration(Motion.CONTROL).setInterpolator(Motion.FAST_OUT_SLOW_IN).start();
            }
            candle.addView(st);
        } else shown.remove("stepper");
        heading("לימוד יומי");
        LinearLayout learn = card();
        LinearLayout cycles = group(learn, "מסלולים שיוצגו", "הלימוד היומי נפתח מתפריט \"עוד\" ומחושב לכל תאריך");
        java.util.Set<String> hidden = prefs.learningHidden();
        for (com.galaxyjewishcalendar.revived.calendar.DailyLearning.Cycle c : com.galaxyjewishcalendar.revived.calendar.DailyLearning.Cycle.values()) {
            boolean on = !hidden.contains(c.id);
            cycles.addView(switchRow("learn:" + c.id, c.label, null, on, () -> { prefs.setLearningShown(c.id, !on); changed(); }));
        }
        heading("תזכורות");
        LinearLayout reminders = card();
        reminders.addView(remindersRow());
        // this edition has no update check (it never goes online), so no "updates" group here
        heading("על האפליקציה");
        LinearLayout about = card();
        about.addView(brandBlock());
        about.addView(Widgets.divider(ctx));
        about.addView(contactBlock());
        column.addView(licenseLine());
        column.addView(versionLine()); // the version stays the very last line, as in the original app
    }

    /** Save the appearance choice and rebuild the whole screen in the new colours (every view reads the colours when it is built). */
    private void setTheme(int mode) {
        if (prefs.themeMode() == mode) return;
        prefs.setThemeMode(mode);
        Colors.apply(ctx, mode);
        if (ctx instanceof android.app.Activity) ((android.app.Activity) ctx).recreate();
    }

    /**
     * Whose app this is: both logos on a white plate (they are drawn for white, so the plate stays white on the dark theme too), the
     * name, and where the code comes from.
     */
    private View brandBlock() {
        LinearLayout b = new LinearLayout(ctx);
        b.setOrientation(VERTICAL);
        b.setPadding(Ui.dpi(ctx, 16), Ui.dpi(ctx, 16), Ui.dpi(ctx, 16), Ui.dpi(ctx, 14));
        LinearLayout plate = new LinearLayout(ctx);
        plate.setGravity(Gravity.CENTER_VERTICAL);
        android.graphics.drawable.GradientDrawable pg = Ui.round(ctx, Colors.PLATE, 14);
        pg.setStroke(Ui.dpi(ctx, 1), Colors.DIVIDER);
        plate.setBackground(pg);
        plate.setPadding(Ui.dpi(ctx, 12), Ui.dpi(ctx, 14), Ui.dpi(ctx, 12), Ui.dpi(ctx, 14));
        plate.addView(logo(R.drawable.brand_logo_magen, "מגן עיניי, להכניס טוב לבית"), new LayoutParams(0, Ui.dpi(ctx, 128), 1));
        View rule = new View(ctx);
        rule.setBackgroundColor(0xFFE3E7EB); // on the white plate in both themes
        LayoutParams rp = new LayoutParams(Ui.dpi(ctx, 1), Ui.dpi(ctx, 96));
        rp.setMargins(Ui.dpi(ctx, 10), 0, Ui.dpi(ctx, 10), 0);
        plate.addView(rule, rp);
        plate.addView(logo(R.drawable.brand_logo_netluk, "נטלוק, מפתחים טכנולוגיה נקייה, בשבילך"), new LayoutParams(0, Ui.dpi(ctx, 128), 1));
        b.addView(plate);
        TextView name = Widgets.text(ctx, 19, Colors.TEXT, Fonts.displayBold(ctx));
        name.setText("תאריך עברי");
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, Ui.dpi(ctx, 14), 0, 0);
        Ui.heading(name);
        b.addView(name);
        TextView by = Widgets.text(ctx, 15, Colors.GOLD, Typeface.create("sans-serif-medium", Typeface.BOLD));
        by.setText("מבית מגן עיניי ונטלוק");
        by.setGravity(Gravity.CENTER);
        b.addView(by);
        TextView note = Widgets.text(ctx, 14, Colors.MUTED, Typeface.DEFAULT);
        note.setText("לוח שנה עברי-לועזי עם זמני היום לפי המיקום. כל החישובים נעשים בטלפון, בלי אינטרנט, בלי פרסומות ובלי חשבון.");
        note.setGravity(Gravity.CENTER);
        note.setLineSpacing(0, 1.15f);
        note.setPadding(0, Ui.dpi(ctx, 10), 0, 0);
        b.addView(note);
        return b;
    }

    /** The business's contact details: each row opens the matching app (browser, dialer, mail, maps) and reads aloud as label + value. */
    private View contactBlock() {
        LinearLayout c = new LinearLayout(ctx);
        c.setOrientation(VERTICAL);
        c.setPadding(0, Ui.dpi(ctx, 4), 0, Ui.dpi(ctx, 4));
        c.addView(contactRow(R.drawable.ic_external, "אתר האינטרנט", "www.magenenay.co.il", "https://www.magenenay.co.il"));
        c.addView(contactRow(R.drawable.ic_bell, "טלפון", "08-9951414", "tel:089951414"));
        c.addView(contactRow(R.drawable.ic_events, "אימייל", "magenenay@gmail.com", "mailto:magenenay@gmail.com"));
        c.addView(contactRow(R.drawable.ic_pin, "כתובת", "בורוכוב 1, אשקלון", "geo:0,0?q=בורוכוב 1 אשקלון"));
        return c;
    }

    private View contactRow(int icon, String label, String value, String uri) {
        View row = Widgets.linkRow(ctx, icon, value, label, () -> {
            try { ctx.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
            catch (ActivityNotFoundException e) { /* no app to open this kind of link: nothing to do */ }
        }, Widgets.icon(ctx, R.drawable.ic_external, Colors.DISABLED_TEXT, 24));
        row.setContentDescription(label + ": " + value);
        return row;
    }

    /** One small, quiet line: this app is a modified version of free software, as its licence (GPL-3.0) requires it to state. */
    /** This edition's public source (GPL-3.0): the fork's branch that holds it. */
    static final String SOURCE_URL = "https://github.com/magenenay-lab/Galaxy-Jewish-Calendar-Revived/tree/magen-einai";

    /** The licence in one small line; a tap opens the source code. */
    private TextView licenseLine() {
        TextView t = Widgets.text(ctx, 12, Colors.DISABLED_TEXT, Typeface.DEFAULT);
        t.setText("מבוסס על תוכנה חופשית, עם שינויים, ברישיון GPL-3.0. קוד המקור פתוח: github.com/magenenay-lab. טבלאות הלימוד היומי נוצרו מ־hebcal (רישיון BSD).");
        t.setGravity(Gravity.CENTER);
        t.setLineSpacing(0, 1.1f);
        t.setPadding(Ui.dpi(ctx, 24), Ui.dpi(ctx, 16), Ui.dpi(ctx, 24), Ui.dpi(ctx, 4));
        t.setContentDescription("קוד המקור של האפליקציה, ברישיון GPL-3.0. לחיצה פותחת אותו בדפדפן");
        t.setBackground(Ui.ripple(ctx, 0x00000000, 12));
        t.setClickable(true);
        t.setOnClickListener(v -> {
            try { ctx.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(SOURCE_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
            catch (android.content.ActivityNotFoundException e) { /* no browser: nothing happens */ }
        });
        return t;
    }

    private View logo(int res, String description) {
        android.widget.ImageView v = new android.widget.ImageView(ctx);
        v.setImageResource(res);
        v.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        v.setAdjustViewBounds(true);
        v.setContentDescription(description);
        return v;
    }

    private View remindersRow() {
        View row = Widgets.linkRow(ctx, R.drawable.ic_bell, "תזכורות לזמני היום", remindersSummary.get(), () -> { if (onReminders != null) onReminders.run(); }, Widgets.chevron(ctx));
        row.setContentDescription("תזכורות לזמני היום, " + remindersSummary.get());
        return row;
    }

    /** The installed version, small and quiet at the very bottom: it tells which build is running, for bug reports. */
    private TextView versionLine() {
        String v = "?";
        try { v = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0).versionName; } catch (PackageManager.NameNotFoundException ignored) { /* shows "?" */ }
        TextView t = Widgets.text(ctx, 14, Colors.MUTED, Typeface.DEFAULT);
        // the number is its own left-to-right run, so "0.2.2-beta" keeps its order in the right-to-left line
        t.setText("גרסה " + android.text.BidiFormatter.getInstance(true).unicodeWrap(v, android.text.TextDirectionHeuristics.LTR));
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dpi(ctx, 16), Ui.dpi(ctx, 16), Ui.dpi(ctx, 16), Ui.dpi(ctx, 12));
        return t;
    }

    private LinearLayout group(LinearLayout parent, String title, String subtitle) {
        LinearLayout g = new LinearLayout(ctx);
        g.setOrientation(VERTICAL);
        TextView t = Widgets.text(ctx, 17, Colors.TEXT, Typeface.create("sans-serif-medium", Typeface.BOLD));
        t.setText(title);
        Ui.heading(t);
        t.setPadding(Ui.dpi(ctx, 16), Ui.dpi(ctx, 14), Ui.dpi(ctx, 16), Ui.dpi(ctx, subtitle == null ? 2 : 0));
        g.addView(t);
        if (subtitle != null) {
            TextView s = Widgets.text(ctx, 14, Colors.DISABLED_TEXT, Typeface.DEFAULT);
            s.setText(subtitle);
            s.setPadding(Ui.dpi(ctx, 16), 0, Ui.dpi(ctx, 16), Ui.dpi(ctx, 4));
            g.addView(s);
        }
        parent.addView(g, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        return g;
    }

    private TextView caption(String s) {
        TextView t = Widgets.text(ctx, 14, Colors.MUTED, Typeface.DEFAULT);
        t.setText(s);
        t.setLineSpacing(0, 1.15f);
        t.setPadding(Ui.dpi(ctx, 16), Ui.dpi(ctx, 8), Ui.dpi(ctx, 16), Ui.dpi(ctx, 14));
        return t;
    }

    /** The shared switch row; it eases from what the previous build of this screen showed. */
    private View switchRow(String key, String title, String help, boolean on, Runnable toggle) {
        Boolean was = shown.put(key, on);
        SwitchRow r = new SwitchRow(ctx, title, help, was == null ? on : was, toggle);
        if (was != null && was != on) r.set(on, help, true);
        return r;
    }

    /** The shared radio row (the same one the event form and the reminders use); it eases from what the previous build showed. */
    private View radio(String key, String title, String help, boolean sel, Runnable pick) {
        Boolean was = shown.put(key, sel);
        OptionRow r = new OptionRow(ctx, title, help, was == null ? sel : was, pick);
        if (was != null && was != sel) r.select(sel, true);
        return Widgets.inset(r);
    }

    /** -5, -1, number, +1, +5 (the same look as the date picker's quick jump). */
    private View stepper(int value) {
        LinearLayout row = new LinearLayout(ctx);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dpi(ctx, 16), Ui.dpi(ctx, 4), Ui.dpi(ctx, 16), Ui.dpi(ctx, 16));
        row.addView(stepButton("−5", "הפחת 5 דקות", value - 5));
        row.addView(stepButton("−1", "הפחת דקה", value - 1));
        TextView num = Widgets.text(ctx, 24, Colors.TEXT, Typeface.DEFAULT_BOLD);
        num.setText(value + " דק׳");
        num.setGravity(Gravity.CENTER);
        num.setBackground(Ui.round(ctx, Colors.BG, 28));
        num.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(Ui.dpi(ctx, 112), Ui.dpi(ctx, 56));
        np.setMargins(Ui.dpi(ctx, 4), 0, Ui.dpi(ctx, 4), 0);
        row.addView(num, np);
        row.addView(stepButton("+1", "הוסף דקה", value + 1));
        row.addView(stepButton("+5", "הוסף 5 דקות", value + 5));
        return row;
    }

    private View stepButton(String label, String description, int target) {
        TextView b = Widgets.text(ctx, 16, Colors.TEXT, Typeface.DEFAULT_BOLD);
        b.setText(label);
        b.setTextDirection(View.TEXT_DIRECTION_LTR);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Widgets.ring(ctx, 0x00000000, Widgets.EDGE, 24));
        b.setContentDescription(description);
        b.setClickable(true);
        b.setOnClickListener(v -> { prefs.setCandle(Prefs.clampCandle(target), true); changed(); });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dpi(ctx, 48), 1);
        lp.setMargins(Ui.dpi(ctx, 2), 0, Ui.dpi(ctx, 2), 0);
        b.setLayoutParams(lp);
        return b;
    }
}
