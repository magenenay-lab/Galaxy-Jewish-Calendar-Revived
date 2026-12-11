package com.galaxyjewishcalendar.revived;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;
import com.galaxyjewishcalendar.revived.ui.Colors;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/** This edition's two ways to share: a link to the app, and a picture of the calendar as it is on the screen. */
public final class Sharing {
    private Sharing() {}

    /** Where the app is published (Google Play, under this edition's application id). */
    public static String storeUrl(android.content.Context c) { return "https://play.google.com/store/apps/details?id=" + c.getPackageName().replace(".debug", ""); }

    public static String appText(android.content.Context c) {
        return "תאריך עברי: לוח שנה עברי ולועזי עם זמני היום, לימוד יומי ותזכורות. מבית מגן עיניי.\n" + storeUrl(c);
    }

    public static void shareApp(Activity a) {
        Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, appText(a));
        start(a, Intent.createChooser(send, "שיתוף האפליקציה"));
    }

    /**
     * The calendar screen as it looks now, with a thin line under it that says where it comes from. The picture is drawn here;
     * writing it to a file happens off the main thread, then the share sheet opens. {@code onFail} runs (on the main thread) if
     * the picture could not be made.
     */
    public static void shareScreen(Activity a, View screen, Runnable onFail) {
        if (screen.getWidth() == 0 || screen.getHeight() == 0) { onFail.run(); return; }
        float dp = a.getResources().getDisplayMetrics().density;
        int foot = Math.round(40 * dp);
        Bitmap b = Bitmap.createBitmap(screen.getWidth(), screen.getHeight() + foot, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(Colors.BG);
        screen.draw(c);
        Paint bar = new Paint();
        bar.setColor(Colors.BAR);
        c.drawRect(0, screen.getHeight(), b.getWidth(), b.getHeight(), bar);
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setColor(Colors.GRAY);
        t.setTextSize(14 * dp);
        t.setTypeface(Typeface.DEFAULT);
        t.setTextAlign(Paint.Align.CENTER);
        c.drawText("תאריך עברי · מבית מגן עיניי · www.magenenay.co.il", b.getWidth() / 2f, screen.getHeight() + foot / 2f + 5 * dp, t);
        android.content.Context app = a.getApplicationContext();
        Thread w = new Thread(() -> {
            File f = write(app, b);
            a.runOnUiThread(() -> {
                if (f == null) { onFail.run(); return; }
                Intent send = new Intent(Intent.ACTION_SEND).setType("image/png")
                        .putExtra(Intent.EXTRA_STREAM, ShareProvider.uri(a, f.getName()))
                        .putExtra(Intent.EXTRA_TEXT, appText(a))
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                start(a, Intent.createChooser(send, "שיתוף צילום מסך").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
            });
        }, "share-picture");
        w.start();
    }

    /** The picture as a PNG in the shared folder; null when it could not be written. Recycles the bitmap. */
    static File write(android.content.Context c, Bitmap b) {
        File dir = ShareProvider.dir(c);
        File f = new File(dir, "luach.png");
        try {
            if (!dir.isDirectory() && !dir.mkdirs()) return null;
            try (FileOutputStream out = new FileOutputStream(f)) { return b.compress(Bitmap.CompressFormat.PNG, 100, out) ? f : null; }
        } catch (IOException e) {
            return null;
        } finally {
            b.recycle();
        }
    }

    private static void start(Activity a, Intent i) {
        try { a.startActivity(i); } catch (ActivityNotFoundException e) { /* nothing to share with: nothing happens */ }
    }
}
