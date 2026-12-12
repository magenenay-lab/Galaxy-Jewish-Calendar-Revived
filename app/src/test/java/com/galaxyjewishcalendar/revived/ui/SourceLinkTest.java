package com.galaxyjewishcalendar.revived.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.robolectric.Shadows.shadowOf;

import android.content.Intent;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/** GPL-3.0: the About part of the settings says where this edition's source is, and a tap opens it. */
@RunWith(RobolectricTestRunner.class)
public class SourceLinkTest extends AppDriver {
    @Test public void theLicenceLineOpensTheSource() {
        launch();
        while (shadowOf(activity).getNextStartedActivity() != null) { } // the location question at the first start
        tapExact("עוד");
        idle();
        tap("הגדרות");
        idle();
        tap("קוד המקור של האפליקציה");
        idle();
        Intent i = shadowOf(activity).getNextStartedActivity();
        assertNotNull("a browser was asked to open the source", i);
        assertEquals(Intent.ACTION_VIEW, i.getAction());
        assertEquals("https://github.com/magenenay-lab/Galaxy-Jewish-Calendar-Revived/tree/magen-einai", i.getDataString());
    }
}
