package com.galaxyjewishcalendar.revived.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.robolectric.Shadows.shadowOf;

import android.content.Intent;
import android.net.Uri;
import com.galaxyjewishcalendar.revived.ShareProvider;
import java.io.File;
import java.io.FileNotFoundException;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.GraphicsMode;

/** This edition's sharing: a link to the app, and a picture of the calendar handed over read-only. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SharingTest extends AppDriver {
    private Intent sharedFromMenu(String row) {
        while (shadowOf(activity).getNextStartedActivity() != null) { } // the location question at the first start is not ours
        tapExact("עוד");
        idle();
        tap(row);
        idle();
        Intent chooser = shadowOf(activity).getNextStartedActivity();
        for (int i = 0; chooser == null && i < 100; i++) { // the picture is written off the main thread first
            try { Thread.sleep(20); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            idle();
            chooser = shadowOf(activity).getNextStartedActivity();
        }
        assertNotNull("a share sheet opened", chooser);
        assertEquals(Intent.ACTION_CHOOSER, chooser.getAction());
        return chooser.getParcelableExtra(Intent.EXTRA_INTENT);
    }

    @Test public void shareTheAppSendsTheStoreLink() {
        launch();
        Intent send = sharedFromMenu("שיתוף האפליקציה");
        assertEquals("text/plain", send.getType());
        String text = send.getStringExtra(Intent.EXTRA_TEXT);
        assertTrue(text, text.contains("מגן עיניי"));
        assertTrue(text, text.contains("https://play.google.com/store/apps/details?id=com.magenenai.luach"));
    }

    @Test public void shareAScreenshotHandsOverThePictureReadOnly() {
        launch();
        Intent send = sharedFromMenu("שיתוף צילום מסך");
        assertEquals("image/png", send.getType());
        Uri uri = send.getParcelableExtra(Intent.EXTRA_STREAM);
        assertEquals("content", uri.getScheme());
        assertEquals(activity.getPackageName() + ".share", uri.getAuthority());
        assertTrue("only this one app may read it", (send.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0);
        File f = new File(ShareProvider.dir(activity), uri.getLastPathSegment());
        assertTrue("the picture was written", f.isFile() && f.length() > 1000);
    }

    @Test public void theProviderGivesNothingButThatFolderAndOnlyForReading() throws Exception {
        launch();
        ShareProvider p = Robolectric.setupContentProvider(ShareProvider.class, activity.getPackageName() + ".share");
        File dir = ShareProvider.dir(activity);
        assertTrue(dir.isDirectory() || dir.mkdirs());
        assertTrue(new File(dir, "x.png").createNewFile() || new File(dir, "x.png").isFile());
        assertNotNull(p.openFile(ShareProvider.uri(activity, "x.png"), "r"));
        try { p.openFile(ShareProvider.uri(activity, "x.png"), "w"); fail("writing must be refused"); } catch (SecurityException expected) { }
        for (String bad : new String[] {"../shared_prefs/settings.xml", "..", ".hidden", "nothere.png"}) {
            try { p.openFile(Uri.parse("content://" + activity.getPackageName() + ".share/" + Uri.encode(bad)), "r"); fail("refused: " + bad); }
            catch (FileNotFoundException expected) { }
        }
    }
}
