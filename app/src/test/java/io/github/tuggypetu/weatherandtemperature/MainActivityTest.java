package io.github.tuggypetu.weatherandtemperature;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.content.Intent;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import io.github.tuggypetu.weatherandtemperature.settings.SettingsActivity;
import io.github.tuggypetu.weatherandtemperature.testing.FakeLocationProvider;
import io.github.tuggypetu.weatherandtemperature.testing.FakeWeatherRepository;
import io.github.tuggypetu.weatherandtemperature.testing.SampleWeather;
import io.github.tuggypetu.weatherandtemperature.testing.TestApp;

@RunWith(AndroidJUnit4.class)
public class MainActivityTest {

    @Before
    public void setUp() {
        TestApp.install(new FakeWeatherRepository(SampleWeather.lisbonAfternoon()), new FakeLocationProvider());
    }

    @Test
    public void startsOnTheWeatherTab() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                assertEquals(activity.getString(R.string.title_weather), title(activity));
                FragmentManager fragments = activity.getSupportFragmentManager();
                Fragment weather = fragments.findFragmentByTag(MainActivity.TAG_WEATHER);
                assertNotNull(weather);
                assertTrue(weather.isVisible());
                assertNull(fragments.findFragmentByTag(MainActivity.TAG_CONVERTER));
            });
        }
    }

    @Test
    public void switchesTabsAndKeepsTheTabAcrossRecreation() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> selectTab(activity, R.id.nav_converter));
            scenario.onActivity(activity -> assertShowing(activity, MainActivity.TAG_CONVERTER, R.string.title_converter));

            scenario.recreate();
            scenario.onActivity(activity -> {
                assertShowing(activity, MainActivity.TAG_CONVERTER, R.string.title_converter);
                BottomNavigationView navigation = activity.findViewById(R.id.bottom_navigation);
                assertEquals(R.id.nav_converter, navigation.getSelectedItemId());
            });

            scenario.onActivity(activity -> selectTab(activity, R.id.nav_weather));
            scenario.onActivity(activity -> assertShowing(activity, MainActivity.TAG_WEATHER, R.string.title_weather));
        }
    }

    @Test
    public void settingsActionOpensTheSettings() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                MaterialToolbar toolbar = activity.findViewById(R.id.toolbar);
                assertTrue(toolbar.getMenu().performIdentifierAction(R.id.action_settings, 0));
                Intent started = shadowOf(activity).getNextStartedActivity();
                assertEquals(SettingsActivity.class.getName(), started.getComponent().getClassName());
            });
        }
    }

    private static void selectTab(MainActivity activity, int itemId) {
        BottomNavigationView navigation = activity.findViewById(R.id.bottom_navigation);
        navigation.setSelectedItemId(itemId);
    }

    private static void assertShowing(MainActivity activity, String tag, int title) {
        assertEquals(activity.getString(title), title(activity));
        for (Fragment fragment : activity.getSupportFragmentManager().getFragments()) {
            assertEquals(fragment.getTag(), tag.equals(fragment.getTag()), !fragment.isHidden());
        }
    }

    private static String title(MainActivity activity) {
        MaterialToolbar toolbar = activity.findViewById(R.id.toolbar);
        return String.valueOf(toolbar.getTitle());
    }
}
