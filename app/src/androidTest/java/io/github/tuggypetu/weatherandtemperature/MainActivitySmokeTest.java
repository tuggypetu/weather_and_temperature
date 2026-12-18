package io.github.tuggypetu.weatherandtemperature;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

/** Runs on a device or emulator: ./gradlew connectedDebugAndroidTest */
@RunWith(AndroidJUnit4.class)
public class MainActivitySmokeTest {

    @Test
    public void debugBuildsHaveTheirOwnPackageName() {
        assertEquals("io.github.tuggypetu.weatherandtemperature.debug",
                InstrumentationRegistry.getInstrumentation().getTargetContext().getPackageName());
    }

    @Test
    public void convertsATemperature() {
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.nav_converter)).perform(click());
            onView(withId(R.id.unit_celsius)).perform(click());
            onView(withId(R.id.input)).perform(replaceText("100"));
            onView(withId(R.id.value_fahrenheit)).check(matches(withText("212 °F")));
            onView(withId(R.id.value_kelvin)).check(matches(isDisplayed()));
        }
    }
}
