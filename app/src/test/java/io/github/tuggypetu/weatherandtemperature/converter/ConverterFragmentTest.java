package io.github.tuggypetu.weatherandtemperature.converter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import android.view.View;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputLayout;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.function.Consumer;

import io.github.tuggypetu.weatherandtemperature.MainActivity;
import io.github.tuggypetu.weatherandtemperature.R;
import io.github.tuggypetu.weatherandtemperature.testing.FakeLocationProvider;
import io.github.tuggypetu.weatherandtemperature.testing.FakeWeatherRepository;
import io.github.tuggypetu.weatherandtemperature.testing.TestApp;

@RunWith(AndroidJUnit4.class)
public class ConverterFragmentTest {

    @Before
    public void setUp() {
        TestApp.install(new FakeWeatherRepository(null), new FakeLocationProvider());
    }

    /** Opens the converter tab and runs the check on the activity's thread. */
    private void onConverter(Consumer<MainActivity> check) {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                BottomNavigationView navigation = activity.findViewById(R.id.bottom_navigation);
                navigation.setSelectedItemId(R.id.nav_converter);
            });
            scenario.onActivity(check::accept);
        }
    }

    @Test
    public void startsInTheTemperatureUnitFromTheSettings() {
        TestApp.useImperialUnits();
        onConverter(activity -> {
            MaterialButtonToggleGroup toggle = activity.findViewById(R.id.unit_toggle);
            assertEquals(R.id.unit_fahrenheit, toggle.getCheckedButtonId());
        });
    }

    @Test
    public void convertsAsYouType() {
        onConverter(activity -> {
            select(activity, R.id.unit_celsius);
            type(activity, "100");

            assertEquals("212 °F", text(activity, R.id.value_fahrenheit));
            assertEquals("373.15 K", text(activity, R.id.value_kelvin));
            assertEquals(View.GONE, activity.findViewById(R.id.row_celsius).getVisibility());
            assertEquals("°C", String.valueOf(inputLayout(activity).getSuffixText()));
            assertNull(inputLayout(activity).getError());
        });
    }

    @Test
    public void changingTheUnitConvertsTheSameNumber() {
        onConverter(activity -> {
            select(activity, R.id.unit_celsius);
            type(activity, "-40");
            select(activity, R.id.unit_fahrenheit);

            assertEquals("-40 °C", text(activity, R.id.value_celsius));
            assertEquals("233.15 K", text(activity, R.id.value_kelvin));
            assertEquals(View.GONE, activity.findViewById(R.id.row_fahrenheit).getVisibility());
            assertEquals(View.VISIBLE, activity.findViewById(R.id.row_celsius).getVisibility());
        });
    }

    @Test
    public void acceptsACommaAsTheDecimalSeparator() {
        onConverter(activity -> {
            select(activity, R.id.unit_celsius);
            type(activity, "36,6");
            assertEquals("97.88 °F", text(activity, R.id.value_fahrenheit));
        });
    }

    @Test
    public void rejectsTemperaturesBelowAbsoluteZero() {
        onConverter(activity -> {
            select(activity, R.id.unit_kelvin);
            type(activity, "-1");

            assertEquals(activity.getString(R.string.converter_error_below_absolute_zero, "0 K"),
                    String.valueOf(inputLayout(activity).getError()));
            assertEquals(activity.getString(R.string.not_available), text(activity, R.id.value_celsius));
        });
    }

    @Test
    public void rejectsInvalidNumbers() {
        onConverter(activity -> {
            type(activity, "1-2");
            assertEquals(activity.getString(R.string.converter_error_invalid),
                    String.valueOf(inputLayout(activity).getError()));
        });
    }

    @Test
    public void emptyInputIsNotAnError() {
        onConverter(activity -> {
            type(activity, "5");
            type(activity, "");
            assertNull(inputLayout(activity).getError());
            assertEquals(activity.getString(R.string.not_available), text(activity, R.id.value_kelvin));
        });
    }

    @Test
    public void presetsUseTheSelectedUnit() {
        onConverter(activity -> {
            select(activity, R.id.unit_fahrenheit);
            ChipGroup presets = activity.findViewById(R.id.preset_chips);
            Chip boiling = (Chip) presets.getChildAt(3);

            assertEquals("Water boils 212 °F", boiling.getText().toString());
            boiling.performClick();

            assertEquals("212", text(activity, R.id.input));
            assertEquals("100 °C", text(activity, R.id.value_celsius));
        });
    }

    @Test
    public void keepsTheUnitAndValueAcrossRecreation() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                BottomNavigationView navigation = activity.findViewById(R.id.bottom_navigation);
                navigation.setSelectedItemId(R.id.nav_converter);
            });
            scenario.onActivity(activity -> {
                select(activity, R.id.unit_kelvin);
                type(activity, "300");
            });

            scenario.recreate();

            scenario.onActivity(activity -> {
                MaterialButtonToggleGroup toggle = activity.findViewById(R.id.unit_toggle);
                assertEquals(R.id.unit_kelvin, toggle.getCheckedButtonId());
                assertEquals("26.85 °C", text(activity, R.id.value_celsius));
            });
        }
    }

    private static void select(MainActivity activity, int buttonId) {
        MaterialButtonToggleGroup toggle = activity.findViewById(R.id.unit_toggle);
        toggle.check(buttonId);
    }

    private static void type(MainActivity activity, String text) {
        TextView input = activity.findViewById(R.id.input);
        input.setText(text);
    }

    private static TextInputLayout inputLayout(MainActivity activity) {
        return activity.findViewById(R.id.input_layout);
    }

    private static String text(MainActivity activity, int id) {
        TextView view = activity.findViewById(id);
        return view.getText().toString();
    }
}
