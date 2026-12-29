package com.galaxyjewishcalendar.revived.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import com.galaxyjewishcalendar.revived.Prefs;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

/**
 * The phone switching dark / light (by hand, or on its evening schedule) while the app is open: nothing open closes and nothing typed
 * is lost. With the appearance on automatic the new colours come once the month is alone on screen; light or dark chosen in the app
 * stays as it is.
 */
@RunWith(RobolectricTestRunner.class)
public class DarkModeSwitchTest extends AppDriver {

    @Test public void anOpenFormAndWhatWasTypedSurviveTheSwitch() {
        launch();
        assertFalse("the phone starts light", Colors.dark());
        tap("אירוע חדש");
        type("כותרת", "פגישה");
        Activity before = activity;

        phoneTurns(true);
        assertSame("the screen is not built again under the form", before, controller.get());
        assertEquals("פגישה", fieldText("כותרת"));
        assertFalse("the new colours wait while the form is open", Colors.dark());
    }

    @Test public void theNewColoursComeOnceTheMonthIsAloneOnScreen() {
        launch();
        tap("זמני היום");
        assertTrue(has("זמני היום"));
        Activity before = activity;

        phoneTurns(true);
        assertSame("the times card stays open", before, controller.get());
        assertFalse(Colors.dark());

        back(); // the card closes: now nothing is open
        assertNotSame("the screen is built again", before, controller.get());
        assertTrue("in the dark set", Colors.dark());
    }

    @Test public void lightChosenInTheAppStaysLight() {
        launch();
        new Prefs(activity).setThemeMode(Prefs.THEME_LIGHT);
        restart();
        Activity before = activity;

        phoneTurns(true);
        assertSame("nothing to draw again", before, controller.get());
        assertFalse(Colors.dark());
    }

    /** The phone's dark mode changes and the system tells the open screen (Robolectric rebuilds it unless the manifest keeps it). */
    private void phoneTurns(boolean night) {
        RuntimeEnvironment.setQualifiers(night ? "+night" : "+notnight");
        controller.configurationChange(RuntimeEnvironment.getApplication().getResources().getConfiguration());
        idle();
        activity = controller.get();
    }
}
