package com.galaxyjewishcalendar.revived.ui;

import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * Pictures of the main screens in the light and the dark theme, for checking the look without a phone. Runs only when asked for
 * ({@code ./gradlew testDebugUnitTest --tests '*BrandScreensTest' -PbrandShots}); the pictures go to app/build/brand-shots/.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class BrandScreensTest extends AppDriver {

    private static boolean wanted() { return System.getProperty("brandShots") != null; }

    private void shoot(String name) throws Exception {
        idle();
        View root = activity.getWindow().getDecorView();
        Bitmap b = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(b));
        File dir = new File("build/brand-shots");
        assertTrue(dir.isDirectory() || dir.mkdirs());
        try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) { b.compress(Bitmap.CompressFormat.PNG, 100, out); }
    }

    private void tour(String theme) throws Exception {
        launch();
        shoot(theme + "-1-home");
        tap("זמני היום");
        advance(2000);
        shoot(theme + "-2-times");
        back();
        advance(1000);
        tap("עוד");
        advance(1000);
        shoot(theme + "-3-menu");
        back();
        advance(1000);
        // the bottom-up settings page, scrolled to the end where the brand card is
        tap("עוד");
        advance(500);
        tap("הגדרות");
        advance(2000);
        shoot(theme + "-4-settings");
        android.widget.ScrollView sv = findScroll(activity.getWindow().getDecorView());
        if (sv != null) { sv.scrollTo(0, 100000); shoot(theme + "-5-about"); }
    }

    private static android.widget.ScrollView findScroll(View v) {
        if (v instanceof android.widget.ScrollView && v.isShown() && ((android.widget.ScrollView) v).getChildAt(0).getHeight() > v.getHeight() * 2) return (android.widget.ScrollView) v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = g.getChildCount() - 1; i >= 0; i--) { android.widget.ScrollView s = findScroll(g.getChildAt(i)); if (s != null) return s; }
        }
        return null;
    }

    @Test @Config(qualifiers = "w384dp-h832dp-xxhdpi-notnight")
    public void light() throws Exception { assumeTrue(wanted()); tour("light"); }

    @Test @Config(qualifiers = "w384dp-h832dp-xxhdpi-night")
    public void dark() throws Exception { assumeTrue(wanted()); tour("dark"); }

    @Test @Config(qualifiers = "w360dp-h740dp-xxhdpi-notnight")
    public void smallLight() throws Exception { assumeTrue(wanted()); launch(); shoot("small-light-home"); }
}
