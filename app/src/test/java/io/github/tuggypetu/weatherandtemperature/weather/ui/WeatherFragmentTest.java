package io.github.tuggypetu.weatherandtemperature.weather.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputLayout;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import io.github.tuggypetu.weatherandtemperature.MainActivity;
import io.github.tuggypetu.weatherandtemperature.R;
import io.github.tuggypetu.weatherandtemperature.testing.FakeLocationProvider;
import io.github.tuggypetu.weatherandtemperature.testing.FakeWeatherRepository;
import io.github.tuggypetu.weatherandtemperature.testing.SampleWeather;
import io.github.tuggypetu.weatherandtemperature.testing.TestApp;
import io.github.tuggypetu.weatherandtemperature.weather.data.WeatherException;

@RunWith(AndroidJUnit4.class)
public class WeatherFragmentTest {

    private FakeWeatherRepository repository;

    @Before
    public void setUp() {
        repository = new FakeWeatherRepository(SampleWeather.lisbonAfternoon());
        TestApp.install(repository, new FakeLocationProvider());
        TestApp.useMetricUnits();
    }

    @Test
    public void invitesToSearchOnFirstLaunch() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            TestApp.idle();
            scenario.onActivity(activity -> {
                assertEquals(View.VISIBLE, activity.findViewById(R.id.empty_state).getVisibility());
                assertEquals(View.GONE, activity.findViewById(R.id.content).getVisibility());
                assertEquals(View.GONE, activity.findViewById(R.id.error_state).getVisibility());
                assertEquals(View.GONE, activity.findViewById(R.id.recent_scroll).getVisibility());
            });
        }
    }

    @Test
    public void searchShowsTheWeather() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> search(activity, "Lisbon"));
            TestApp.idle();
            scenario.onActivity(activity -> {
                assertEquals(View.VISIBLE, activity.findViewById(R.id.content).getVisibility());
                assertEquals(View.GONE, activity.findViewById(R.id.empty_state).getVisibility());
                assertEquals("Lisbon, PT", text(activity, R.id.location_name));
                assertEquals("24°C", text(activity, R.id.current_temperature));
                assertEquals("Few clouds", text(activity, R.id.current_description));
                assertEquals(8, ((LinearLayout) activity.findViewById(R.id.hourly_container)).getChildCount());
                assertEquals(5, ((LinearLayout) activity.findViewById(R.id.daily_container)).getChildCount());
                assertEquals(View.VISIBLE, activity.findViewById(R.id.attribution).getVisibility());

                ChipGroup recents = activity.findViewById(R.id.recent_chips);
                assertEquals(1, recents.getChildCount());
                assertEquals("Lisbon, PT", ((Chip) recents.getChildAt(0)).getText().toString());
            });
        }
    }

    @Test
    public void usesTheTemperatureUnitFromTheSettings() {
        TestApp.useImperialUnits();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> search(activity, "Lisbon"));
            TestApp.idle();
            scenario.onActivity(activity -> assertEquals("76°F", text(activity, R.id.current_temperature)));
        }
    }

    @Test
    public void reloadsTheLastPlaceOnLaunch() {
        repository.report = SampleWeather.tokyoNight();
        TestApp.settings().setLastPlace(SampleWeather.TOKYO);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            TestApp.idle();
            scenario.onActivity(activity -> assertEquals("Tokyo, JP", text(activity, R.id.location_name)));
            assertEquals(SampleWeather.TOKYO, repository.queries.get(0).place);
        }
    }

    @Test
    public void cityNotFoundShowsAnErrorWithRetry() {
        repository.error = WeatherException.Reason.NOT_FOUND;
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> search(activity, "Atlantis"));
            TestApp.idle();
            scenario.onActivity(activity -> {
                assertEquals(View.VISIBLE, activity.findViewById(R.id.error_state).getVisibility());
                assertEquals(activity.getString(R.string.error_not_found), text(activity, R.id.error_message));

                repository.error = null;
                activity.findViewById(R.id.retry_button).performClick();
            });
            TestApp.idle();
            scenario.onActivity(activity -> {
                assertEquals(View.VISIBLE, activity.findViewById(R.id.content).getVisibility());
                assertEquals(View.GONE, activity.findViewById(R.id.error_state).getVisibility());
            });
        }
    }

    @Test
    public void emptySearchAsksForACity() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                search(activity, "  ");
                TextInputLayout layout = activity.findViewById(R.id.search_layout);
                assertEquals(activity.getString(R.string.search_empty_error), String.valueOf(layout.getError()));
            });
            assertTrue(repository.queries.isEmpty());
        }
    }

    @Test
    public void recentSearchesCanBeReopenedAndRemoved() {
        TestApp.settings().addRecentPlace(SampleWeather.TOKYO);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            TestApp.idle();
            scenario.onActivity(activity -> {
                ChipGroup recents = activity.findViewById(R.id.recent_chips);
                recents.getChildAt(0).performClick();
            });
            TestApp.idle();
            assertEquals(SampleWeather.TOKYO, repository.queries.get(0).place);

            scenario.onActivity(activity -> {
                ChipGroup recents = activity.findViewById(R.id.recent_chips);
                // The fake answers with Lisbon's report, so Lisbon now comes before Tokyo.
                assertEquals(2, recents.getChildCount());
                Chip first = (Chip) recents.getChildAt(0);
                first.performCloseIconClick();
                assertEquals(1, recents.getChildCount());
            });
        }
    }

    @Test
    public void clearingTheHistoryInSettingsClearsTheScreen() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> search(activity, "Lisbon"));
            TestApp.idle();

            // As if the user cleared the history in the settings screen and came back.
            scenario.moveToState(Lifecycle.State.STARTED);
            TestApp.settings().clearHistory();
            scenario.moveToState(Lifecycle.State.RESUMED);
            TestApp.idle();

            scenario.onActivity(activity -> {
                assertEquals(View.VISIBLE, activity.findViewById(R.id.empty_state).getVisibility());
                assertEquals(View.GONE, activity.findViewById(R.id.content).getVisibility());
                assertEquals(View.GONE, activity.findViewById(R.id.recent_scroll).getVisibility());
            });
        }
    }

    private static void search(MainActivity activity, String city) {
        EditText input = activity.findViewById(R.id.search_input);
        input.setText(city);
        input.onEditorAction(EditorInfo.IME_ACTION_SEARCH);
    }

    private static String text(MainActivity activity, int id) {
        TextView view = activity.findViewById(id);
        return view.getText().toString();
    }
}
