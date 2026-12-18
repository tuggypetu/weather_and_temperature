package io.github.tuggypetu.weatherandtemperature.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Dialog;
import android.content.DialogInterface;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowToast;

import io.github.tuggypetu.weatherandtemperature.BuildConfig;
import io.github.tuggypetu.weatherandtemperature.R;
import io.github.tuggypetu.weatherandtemperature.testing.FakeLocationProvider;
import io.github.tuggypetu.weatherandtemperature.testing.FakeWeatherRepository;
import io.github.tuggypetu.weatherandtemperature.testing.SampleWeather;
import io.github.tuggypetu.weatherandtemperature.testing.TestApp;

@RunWith(AndroidJUnit4.class)
public class SettingsActivityTest {

    private FakeWeatherRepository repository;

    @Before
    public void setUp() {
        repository = new FakeWeatherRepository(SampleWeather.lisbonAfternoon());
        repository.cached = SampleWeather.lisbonAfternoon();
        TestApp.install(repository, new FakeLocationProvider());
    }

    @After
    public void tearDown() {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    @Test
    public void showsTheVersion() {
        try (ActivityScenario<SettingsActivity> scenario = ActivityScenario.launch(SettingsActivity.class)) {
            scenario.onActivity(activity -> {
                Preference version = fragment(activity).findPreference(SettingsFragment.KEY_VERSION);
                assertNotNull(version);
                assertEquals(BuildConfig.VERSION_NAME, String.valueOf(version.getSummary()));
            });
        }
    }

    @Test
    public void clearsTheHistoryAfterConfirmation() {
        AppSettings settings = TestApp.settings();
        settings.setLastPlace(SampleWeather.LISBON);
        settings.addRecentPlace(SampleWeather.LISBON);

        try (ActivityScenario<SettingsActivity> scenario = ActivityScenario.launch(SettingsActivity.class)) {
            scenario.onActivity(activity -> click(fragment(activity), SettingsFragment.KEY_CLEAR_HISTORY));
            TestApp.idle();

            AlertDialog dialog = (AlertDialog) ShadowDialog.getLatestDialog();
            assertTrue(dialog.isShowing());
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
            TestApp.idle();

            assertNull(settings.getLastPlace());
            assertTrue(settings.getRecentPlaces().isEmpty());
            assertEquals(1, repository.clearCacheCalls);
            assertEquals(TestApp.app().getString(R.string.history_cleared), ShadowToast.getTextOfLatestToast());
        }
    }

    @Test
    public void cancellingKeepsTheHistory() {
        AppSettings settings = TestApp.settings();
        settings.addRecentPlace(SampleWeather.LISBON);

        try (ActivityScenario<SettingsActivity> scenario = ActivityScenario.launch(SettingsActivity.class)) {
            scenario.onActivity(activity -> click(fragment(activity), SettingsFragment.KEY_CLEAR_HISTORY));
            TestApp.idle();

            AlertDialog dialog = (AlertDialog) ShadowDialog.getLatestDialog();
            dialog.getButton(DialogInterface.BUTTON_NEGATIVE).performClick();
            TestApp.idle();

            assertEquals(1, settings.getRecentPlaces().size());
            assertEquals(0, repository.clearCacheCalls);
        }
    }

    @Test
    public void showsThePrivacyPolicy() {
        try (ActivityScenario<SettingsActivity> scenario = ActivityScenario.launch(SettingsActivity.class)) {
            scenario.onActivity(activity -> click(fragment(activity), SettingsFragment.KEY_PRIVACY_POLICY));
            TestApp.idle();

            Dialog dialog = ShadowDialog.getLatestDialog();
            TextView message = dialog.findViewById(android.R.id.message);
            String text = message.getText().toString();
            assertTrue(text, text.contains("no ads"));
            assertTrue(text, text.contains("OpenWeather"));
            assertNotNull("links are clickable", message.getMovementMethod());
        }
    }

    @Test
    public void appliesTheThemeStraightAway() {
        try (ActivityScenario<SettingsActivity> scenario = ActivityScenario.launch(SettingsActivity.class)) {
            scenario.onActivity(activity -> {
                ListPreference theme = fragment(activity).findPreference(AppSettings.KEY_THEME);
                assertNotNull(theme);
                assertTrue(theme.callChangeListener(AppSettings.THEME_DARK));
            });
            assertEquals(AppCompatDelegate.MODE_NIGHT_YES, AppCompatDelegate.getDefaultNightMode());
        }
    }

    private static SettingsFragment fragment(SettingsActivity activity) {
        return (SettingsFragment) activity.getSupportFragmentManager().findFragmentById(R.id.settings_container);
    }

    private static void click(SettingsFragment fragment, String key) {
        Preference preference = fragment.findPreference(key);
        assertNotNull(preference);
        Preference.OnPreferenceClickListener listener = preference.getOnPreferenceClickListener();
        assertNotNull(listener);
        listener.onPreferenceClick(preference);
    }
}
