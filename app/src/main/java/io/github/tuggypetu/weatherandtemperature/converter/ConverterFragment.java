package io.github.tuggypetu.weatherandtemperature.converter;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.Chip;

import java.util.Locale;

import io.github.tuggypetu.weatherandtemperature.R;
import io.github.tuggypetu.weatherandtemperature.WeatherApp;
import io.github.tuggypetu.weatherandtemperature.databinding.FragmentConverterBinding;

/** Converts a temperature between Celsius, Fahrenheit and Kelvin as the user types. */
public class ConverterFragment extends Fragment {

    private static final String STATE_FROM_UNIT = "from_unit";

    /** Handy reference temperatures, in °C. */
    private enum Preset {
        FREEZING(R.string.preset_freezing, 0),
        ROOM(R.string.preset_room, 21),
        BODY(R.string.preset_body, 37),
        BOILING(R.string.preset_boiling, 100);

        @StringRes
        final int label;
        final double celsius;

        Preset(@StringRes int label, double celsius) {
            this.label = label;
            this.celsius = celsius;
        }
    }

    private FragmentConverterBinding binding;
    private TemperatureUnit fromUnit = TemperatureUnit.CELSIUS;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentConverterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (savedInstanceState != null) {
            fromUnit = parseUnit(savedInstanceState.getString(STATE_FROM_UNIT));
        } else {
            // Start from the unit the user picked for the weather.
            fromUnit = WeatherApp.from(requireContext()).getContainer().getSettings().getTemperatureUnit();
        }
        for (View title : new View[]{binding.resultsTitle, binding.presetsTitle, binding.formulasTitle}) {
            ViewCompat.setAccessibilityHeading(title, true);
        }

        binding.unitToggle.check(buttonFor(fromUnit));
        binding.unitToggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                fromUnit = unitFor(checkedId);
                updateResults();
            }
        });
        binding.input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateResults();
            }
        });

        for (Preset preset : Preset.values()) {
            Chip chip = new Chip(requireContext());
            chip.setTag(preset);
            chip.setOnClickListener(v -> {
                String text = TemperatureConverter.format(presetValue(preset), locale());
                binding.input.setText(text);
                binding.input.setSelection(text.length());
            });
            binding.presetChips.addView(chip);
        }
        updateResults();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_FROM_UNIT, fromUnit.name());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void updateResults() {
        if (binding == null) {
            return;
        }
        binding.inputLayout.setSuffixText(fromUnit.getSymbol());
        binding.rowCelsius.setVisibility(fromUnit == TemperatureUnit.CELSIUS ? View.GONE : View.VISIBLE);
        binding.rowFahrenheit.setVisibility(fromUnit == TemperatureUnit.FAHRENHEIT ? View.GONE : View.VISIBLE);
        binding.rowKelvin.setVisibility(fromUnit == TemperatureUnit.KELVIN ? View.GONE : View.VISIBLE);

        CharSequence text = binding.input.getText();
        String input = text == null ? "" : text.toString();
        Double value = TemperatureConverter.parse(input);
        String error = null;
        if (input.trim().isEmpty()) {
            value = null;
        } else if (value == null) {
            error = getString(R.string.converter_error_invalid);
        } else if (!TemperatureConverter.isPhysicallyPossible(value, fromUnit)) {
            double absoluteZero = fromUnit.fromCelsius(TemperatureConverter.ABSOLUTE_ZERO_CELSIUS);
            error = getString(R.string.converter_error_below_absolute_zero,
                    TemperatureConverter.format(absoluteZero, locale()) + " " + fromUnit.getSymbol());
            value = null;
        }
        binding.inputLayout.setError(error);

        showResult(binding.valueCelsius, R.string.unit_celsius, value, TemperatureUnit.CELSIUS);
        showResult(binding.valueFahrenheit, R.string.unit_fahrenheit, value, TemperatureUnit.FAHRENHEIT);
        showResult(binding.valueKelvin, R.string.unit_kelvin, value, TemperatureUnit.KELVIN);

        // Show the presets in the unit being converted from.
        for (int i = 0; i < binding.presetChips.getChildCount(); i++) {
            Chip chip = (Chip) binding.presetChips.getChildAt(i);
            Preset preset = (Preset) chip.getTag();
            chip.setText(getString(R.string.preset_label, getString(preset.label),
                    TemperatureConverter.format(presetValue(preset), locale()) + " " + fromUnit.getSymbol()));
        }
    }

    private double presetValue(@NonNull Preset preset) {
        return TemperatureConverter.convert(preset.celsius, TemperatureUnit.CELSIUS, fromUnit);
    }

    private void showResult(@NonNull TextView view, @StringRes int unitName, @Nullable Double value,
                            @NonNull TemperatureUnit unit) {
        String text = value == null
                ? getString(R.string.not_available)
                : TemperatureConverter.format(TemperatureConverter.convert(value, fromUnit, unit), locale())
                + " " + unit.getSymbol();
        view.setText(text);
        ((View) view.getParent()).setContentDescription(
                getString(R.string.converter_result_description, getString(unitName), text));
    }

    @NonNull
    private Locale locale() {
        return getResources().getConfiguration().getLocales().get(0);
    }

    @IdRes
    private static int buttonFor(@NonNull TemperatureUnit unit) {
        switch (unit) {
            case FAHRENHEIT:
                return R.id.unit_fahrenheit;
            case KELVIN:
                return R.id.unit_kelvin;
            case CELSIUS:
            default:
                return R.id.unit_celsius;
        }
    }

    @NonNull
    private static TemperatureUnit unitFor(@IdRes int buttonId) {
        if (buttonId == R.id.unit_fahrenheit) {
            return TemperatureUnit.FAHRENHEIT;
        }
        if (buttonId == R.id.unit_kelvin) {
            return TemperatureUnit.KELVIN;
        }
        return TemperatureUnit.CELSIUS;
    }

    @NonNull
    private static TemperatureUnit parseUnit(@Nullable String name) {
        if (name != null) {
            for (TemperatureUnit unit : TemperatureUnit.values()) {
                if (unit.name().equals(name)) {
                    return unit;
                }
            }
        }
        return TemperatureUnit.CELSIUS;
    }
}
