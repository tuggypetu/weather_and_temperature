package io.github.tuggypetu.weatherandtemperature.weather.ui;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.text.format.DateUtils;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.chip.Chip;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.tuggypetu.weatherandtemperature.Links;
import io.github.tuggypetu.weatherandtemperature.R;
import io.github.tuggypetu.weatherandtemperature.WeatherApp;
import io.github.tuggypetu.weatherandtemperature.databinding.FragmentWeatherBinding;
import io.github.tuggypetu.weatherandtemperature.databinding.ItemDailyBinding;
import io.github.tuggypetu.weatherandtemperature.databinding.ItemDetailBinding;
import io.github.tuggypetu.weatherandtemperature.databinding.ItemHourlyBinding;
import io.github.tuggypetu.weatherandtemperature.settings.AppSettings;
import io.github.tuggypetu.weatherandtemperature.weather.data.WeatherException;
import io.github.tuggypetu.weatherandtemperature.weather.location.LocationProvider;
import io.github.tuggypetu.weatherandtemperature.weather.model.CurrentConditions;
import io.github.tuggypetu.weatherandtemperature.weather.model.DailyForecast;
import io.github.tuggypetu.weatherandtemperature.weather.model.ForecastEntry;
import io.github.tuggypetu.weatherandtemperature.weather.model.Place;
import io.github.tuggypetu.weatherandtemperature.weather.model.WeatherReport;

/** Current weather, the next 24 hours and a 5-day forecast for a searched place or the device location. */
public class WeatherFragment extends Fragment {

    private static final String STATE_LAST_MESSAGE = "last_message_id";

    private FragmentWeatherBinding binding;
    private WeatherViewModel viewModel;
    private AppSettings settings;
    private ActivityResultLauncher<String> locationPermissionRequest;
    private final List<ItemDetailBinding> detailTiles = new ArrayList<>();
    private long lastShownMessageId;

    private enum Detail {
        HUMIDITY(R.drawable.ic_humidity, R.string.detail_humidity),
        DEW_POINT(R.drawable.ic_thermometer, R.string.detail_dew_point),
        WIND(R.drawable.ic_wind, R.string.detail_wind),
        PRESSURE(R.drawable.ic_pressure, R.string.detail_pressure),
        VISIBILITY(R.drawable.ic_visibility, R.string.detail_visibility),
        CLOUD_COVER(R.drawable.ic_cloud, R.string.detail_cloud_cover),
        SUNRISE(R.drawable.ic_sunrise, R.string.detail_sunrise),
        SUNSET(R.drawable.ic_sunset, R.string.detail_sunset);

        @DrawableRes
        final int icon;
        @StringRes
        final int label;

        Detail(@DrawableRes int icon, @StringRes int label) {
            this.icon = icon;
            this.label = label;
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            lastShownMessageId = savedInstanceState.getLong(STATE_LAST_MESSAGE);
        }
        locationPermissionRequest = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> {
                    if (granted) {
                        viewModel.useDeviceLocation();
                    } else {
                        showLocationPermissionDenied();
                    }
                });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentWeatherBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        settings = WeatherApp.from(requireContext()).getContainer().getSettings();
        viewModel = new ViewModelProvider(this, WeatherViewModel.FACTORY).get(WeatherViewModel.class);

        setUpSearch();
        setUpDetailTiles();
        for (View title : new View[]{binding.hourlyTitle, binding.dailyTitle, binding.detailsTitle}) {
            ViewCompat.setAccessibilityHeading(title, true);
        }

        binding.swipeRefresh.setColorSchemeColors(
                MaterialColors.getColor(view, androidx.appcompat.R.attr.colorPrimary));
        binding.swipeRefresh.setProgressBackgroundColorSchemeColor(
                MaterialColors.getColor(view, com.google.android.material.R.attr.colorSurfaceContainerHigh));
        binding.swipeRefresh.setOnRefreshListener(() -> viewModel.refresh());
        binding.retryButton.setOnClickListener(v -> viewModel.retry());
        binding.emptyLocationButton.setOnClickListener(v -> requestDeviceLocation());
        binding.attribution.setOnClickListener(v -> Links.open(requireContext(), Links.OPENWEATHER));

        // Keep the last items clear of the keyboard and of the gesture area.
        ViewCompat.setOnApplyWindowInsetsListener(binding.scrollView, (v, insets) -> {
            int ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), ime);
            return insets;
        });

        viewModel.getState().observe(getViewLifecycleOwner(), this::render);
    }

    @Override
    public void onResume() {
        super.onResume();
        WeatherUiState state = viewModel.getState().getValue();
        if (state == null) {
            return;
        }
        if (state.report != null && !state.loading && settings.getLastPlace() == null) {
            // The history was cleared in the settings screen: stop showing the old place.
            binding.searchInput.setText(null);
            viewModel.clearReport();
        } else {
            // Units may have changed in the settings screen.
            render(state);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_LAST_MESSAGE, lastShownMessageId);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        detailTiles.clear();
        binding = null;
    }

    private void setUpSearch() {
        binding.searchLayout.setEndIconOnClickListener(v -> requestDeviceLocation());
        binding.searchInput.setOnEditorActionListener((v, actionId, event) -> {
            boolean enterPressed = event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN;
            if (actionId == EditorInfo.IME_ACTION_SEARCH || enterPressed) {
                submitSearch();
                return true;
            }
            return false;
        });
        binding.searchInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.searchLayout.setError(null);
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        });
    }

    private void submitSearch() {
        CharSequence text = binding.searchInput.getText();
        String query = text == null ? "" : text.toString().trim();
        if (query.isEmpty()) {
            binding.searchLayout.setError(getString(R.string.search_empty_error));
            return;
        }
        binding.searchLayout.setError(null);
        hideKeyboard();
        viewModel.search(query);
    }

    private void hideKeyboard() {
        binding.searchInput.clearFocus();
        android.view.inputmethod.InputMethodManager imm =
                ContextCompat.getSystemService(requireContext(), android.view.inputmethod.InputMethodManager.class);
        if (imm != null) {
            imm.hideSoftInputFromWindow(binding.searchInput.getWindowToken(), 0);
        }
    }

    private void setUpDetailTiles() {
        LayoutInflater inflater = getLayoutInflater();
        for (Detail detail : Detail.values()) {
            ItemDetailBinding tile = ItemDetailBinding.inflate(inflater, binding.detailsGrid, false);
            tile.icon.setImageResource(detail.icon);
            tile.label.setText(detail.label);
            tile.tile.setFocusable(true);
            binding.detailsGrid.addView(tile.getRoot());
            detailTiles.add(tile);
        }
    }

    // ---------------------------------------------------------------------------------------
    // Location
    // ---------------------------------------------------------------------------------------

    private void requestDeviceLocation() {
        hideKeyboard();
        Context context = requireContext();
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            viewModel.useDeviceLocation();
        } else if (shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            new MaterialAlertDialogBuilder(context)
                    .setTitle(R.string.location_rationale_title)
                    .setMessage(R.string.location_rationale_message)
                    .setPositiveButton(R.string.action_continue,
                            (dialog, which) -> locationPermissionRequest.launch(Manifest.permission.ACCESS_COARSE_LOCATION))
                    .setNegativeButton(R.string.action_not_now, null)
                    .show();
        } else {
            locationPermissionRequest.launch(Manifest.permission.ACCESS_COARSE_LOCATION);
        }
    }

    private void showLocationPermissionDenied() {
        if (binding == null) {
            return;
        }
        Snackbar snackbar = makeSnackbar(getString(R.string.location_permission_denied));
        if (!shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            // The user chose "Don't allow" permanently: only the system settings can change that.
            snackbar.setAction(R.string.action_open_settings, v -> {
                Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", requireContext().getPackageName(), null));
                startActivitySafely(intent);
            });
        }
        snackbar.show();
    }

    // ---------------------------------------------------------------------------------------
    // Rendering
    // ---------------------------------------------------------------------------------------

    private void render(@NonNull WeatherUiState state) {
        if (binding == null) {
            return;
        }
        WeatherReport report = state.report;
        boolean fullScreenError = state.showsFullScreenError();

        binding.swipeRefresh.setRefreshing(state.loading);
        binding.content.setVisibility(report != null ? View.VISIBLE : View.GONE);
        binding.errorState.setVisibility(fullScreenError ? View.VISIBLE : View.GONE);
        binding.emptyState.setVisibility(report == null && !fullScreenError ? View.VISIBLE : View.GONE);

        if (fullScreenError && state.message != null && state.message.weatherError != null) {
            binding.errorMessage.setText(weatherErrorText(state.message.weatherError));
            lastShownMessageId = state.message.id;
        }
        if (report != null) {
            bindReport(report);
        }
        renderRecentPlaces();

        WeatherUiState.Message message = state.message;
        if (message != null && message.id != lastShownMessageId && !fullScreenError) {
            lastShownMessageId = message.id;
            showMessage(message);
        }
    }

    private void showMessage(@NonNull WeatherUiState.Message message) {
        if (message.weatherError != null) {
            Snackbar snackbar = makeSnackbar(getString(weatherErrorText(message.weatherError)));
            snackbar.setAction(R.string.retry, v -> viewModel.retry());
            snackbar.show();
        } else if (message.locationFailure == LocationProvider.Failure.LOCATION_DISABLED) {
            Snackbar snackbar = makeSnackbar(getString(R.string.location_disabled));
            snackbar.setAction(R.string.action_turn_on,
                    v -> startActivitySafely(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)));
            snackbar.show();
        } else if (message.locationFailure == LocationProvider.Failure.PERMISSION_DENIED) {
            showLocationPermissionDenied();
        } else if (message.locationFailure != null) {
            makeSnackbar(getString(R.string.location_unavailable)).show();
        }
    }

    @NonNull
    private Snackbar makeSnackbar(@NonNull String text) {
        Snackbar snackbar = Snackbar.make(binding.getRoot(), text, Snackbar.LENGTH_LONG);
        View bottomNavigation = requireActivity().findViewById(R.id.bottom_navigation);
        if (bottomNavigation != null) {
            snackbar.setAnchorView(bottomNavigation);
        }
        return snackbar;
    }

    private void startActivitySafely(@NonNull Intent intent) {
        try {
            startActivity(intent);
        } catch (android.content.ActivityNotFoundException e) {
            // Nothing sensible to do on devices without the settings screen.
        }
    }

    @StringRes
    static int weatherErrorText(@NonNull WeatherException.Reason reason) {
        switch (reason) {
            case NETWORK:
                return R.string.error_network;
            case NOT_FOUND:
                return R.string.error_not_found;
            case INVALID_API_KEY:
                return R.string.error_invalid_api_key;
            case MISSING_API_KEY:
                return R.string.error_missing_api_key;
            case RATE_LIMITED:
                return R.string.error_rate_limited;
            case INVALID_RESPONSE:
                return R.string.error_invalid_response;
            case SERVER:
            default:
                return R.string.error_server;
        }
    }

    private void renderRecentPlaces() {
        List<Place> places = settings.getRecentPlaces();
        binding.recentChips.removeAllViews();
        binding.recentScroll.setVisibility(places.isEmpty() ? View.GONE : View.VISIBLE);
        for (Place place : places) {
            Chip chip = new Chip(requireContext());
            chip.setText(place.getDisplayName());
            chip.setCloseIconVisible(true);
            chip.setCloseIconContentDescription(getString(R.string.remove_recent, place.getDisplayName()));
            chip.setOnClickListener(v -> {
                hideKeyboard();
                viewModel.selectPlace(place);
            });
            chip.setOnCloseIconClickListener(v -> {
                settings.removeRecentPlace(place);
                renderRecentPlaces();
            });
            binding.recentChips.addView(chip);
        }
    }

    private WeatherFormatter newFormatter() {
        Context context = requireContext();
        Locale locale = context.getResources().getConfiguration().getLocales().get(0);
        return new WeatherFormatter(locale, settings.getTemperatureUnit(), settings.getWindSpeedUnit(),
                DateFormat.is24HourFormat(context));
    }

    private void bindReport(@NonNull WeatherReport report) {
        WeatherFormatter format = newFormatter();
        CurrentConditions current = report.current;

        // Current conditions card
        binding.hero.setBackgroundResource(ConditionStyle.heroBackground(current.condition, current.night));
        binding.locationName.setText(locationLabel(report.place, format));
        binding.updated.setText(getString(R.string.updated_at, DateUtils.getRelativeTimeSpanString(
                report.fetchedAt, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)));
        binding.currentTemperature.setText(format.temperatureWithUnit(current.temperature));
        binding.currentIcon.setImageResource(ConditionStyle.icon(current.condition, current.night));
        String description = current.description.isEmpty()
                ? getString(ConditionStyle.name(current.condition)) : format.capitalize(current.description);
        binding.currentDescription.setText(description);
        String feelsLike = getString(R.string.feels_like, format.temperature(current.feelsLike));
        DailyForecast today = report.today();
        if (today != null) {
            feelsLike = getString(R.string.separator_dot, feelsLike, getString(R.string.high_low,
                    format.temperature(today.maxTemperature), format.temperature(today.minTemperature)));
        }
        binding.currentFeelsLike.setText(feelsLike);

        bindHourly(report, format);
        bindDaily(report, format);
        binding.forecastUnavailable.setVisibility(report.forecastAvailable ? View.GONE : View.VISIBLE);
        bindDetails(report, format);
    }

    @NonNull
    private String locationLabel(@NonNull Place place, @NonNull WeatherFormatter format) {
        if (place.hasName()) {
            return place.getDisplayName();
        }
        return getString(R.string.coordinates, format.coordinate(place.latitude), format.coordinate(place.longitude));
    }

    private void bindHourly(@NonNull WeatherReport report, @NonNull WeatherFormatter format) {
        LinearLayout container = binding.hourlyContainer;
        container.removeAllViews();
        boolean visible = !report.hourly.isEmpty();
        binding.hourlyTitle.setVisibility(visible ? View.VISIBLE : View.GONE);
        binding.hourlyCard.setVisibility(visible ? View.VISIBLE : View.GONE);
        LayoutInflater inflater = getLayoutInflater();
        for (ForecastEntry entry : report.hourly) {
            ItemHourlyBinding item = ItemHourlyBinding.inflate(inflater, container, false);
            String time = format.hour(entry.time, report.timezoneOffset);
            String temperature = format.temperature(entry.temperature);
            String condition = getString(ConditionStyle.name(entry.condition));
            item.time.setText(time);
            item.icon.setImageResource(ConditionStyle.icon(entry.condition, entry.night));
            item.temperature.setText(temperature);
            String chance = precipitationLabel(entry.precipitationChance, format);
            item.precipitation.setText(chance);
            item.precipitation.setVisibility(chance.isEmpty() ? View.INVISIBLE : View.VISIBLE);
            String spoken = getString(R.string.hourly_item_description, time, temperature, condition);
            if (!chance.isEmpty()) {
                spoken = getString(R.string.separator_dot, spoken, getString(R.string.precipitation_chance, chance));
            }
            item.getRoot().setContentDescription(spoken);
            container.addView(item.getRoot());
        }
    }

    private void bindDaily(@NonNull WeatherReport report, @NonNull WeatherFormatter format) {
        LinearLayout container = binding.dailyContainer;
        container.removeAllViews();
        boolean visible = !report.daily.isEmpty();
        binding.dailyTitle.setVisibility(visible ? View.VISIBLE : View.GONE);
        binding.dailyCard.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (!visible) {
            return;
        }
        double lowest = Double.POSITIVE_INFINITY;
        double highest = Double.NEGATIVE_INFINITY;
        for (DailyForecast day : report.daily) {
            lowest = Math.min(lowest, day.minTemperature);
            highest = Math.max(highest, day.maxTemperature);
        }
        double span = Math.max(highest - lowest, 1);
        long todayEpochDay = Math.floorDiv(report.current.time + report.timezoneOffset, 86_400L);

        LayoutInflater inflater = getLayoutInflater();
        for (DailyForecast day : report.daily) {
            ItemDailyBinding row = ItemDailyBinding.inflate(inflater, container, false);
            String dayName = day.epochDay == todayEpochDay ? getString(R.string.today) : format.dayOfWeek(day.epochDay);
            String min = format.temperature(day.minTemperature);
            String max = format.temperature(day.maxTemperature);
            row.day.setText(dayName);
            row.icon.setImageResource(ConditionStyle.icon(day.condition, false));
            row.min.setText(min);
            row.max.setText(max);
            String chance = precipitationLabel(day.precipitationChance, format);
            row.precipitation.setText(chance);

            // Position the bar for this day's range within the range of the whole week.
            setWeight(row.rangeBefore, (float) ((day.minTemperature - lowest) / span));
            setWeight(row.rangeBar, (float) Math.max((day.maxTemperature - day.minTemperature) / span, 0.04));
            setWeight(row.rangeAfter, (float) ((highest - day.maxTemperature) / span));

            String spoken = getString(R.string.daily_item_description, dayName,
                    getString(ConditionStyle.name(day.condition)), min, max);
            if (!chance.isEmpty()) {
                spoken = getString(R.string.separator_dot, spoken, getString(R.string.precipitation_chance, chance));
            }
            row.getRoot().setContentDescription(spoken);
            container.addView(row.getRoot());
        }
    }

    private static void setWeight(@NonNull View view, float weight) {
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) view.getLayoutParams();
        params.weight = Math.max(weight, 0f);
        view.setLayoutParams(params);
    }

    /** "40%" when precipitation is reasonably likely, otherwise an empty string. */
    @NonNull
    private static String precipitationLabel(double chance, @NonNull WeatherFormatter format) {
        return chance >= 0.1 ? format.probability(chance) : "";
    }

    private void bindDetails(@NonNull WeatherReport report, @NonNull WeatherFormatter format) {
        CurrentConditions current = report.current;
        String notAvailable = getString(R.string.not_available);

        setDetail(Detail.HUMIDITY, format.percent(current.humidity), null);
        double dewPoint = WeatherFormatter.dewPoint(current.temperature, current.humidity);
        setDetail(Detail.DEW_POINT, Double.isNaN(dewPoint) ? notAvailable : format.temperature(dewPoint), null);

        StringBuilder wind = new StringBuilder();
        if (current.windDirection != null) {
            wind.append(getString(R.string.wind_from, WeatherFormatter.compassDirection(current.windDirection)));
        }
        if (current.windGust != null) {
            String gusts = getString(R.string.wind_gusts, format.windSpeed(current.windGust));
            wind.append(wind.length() == 0 ? gusts : " · " + gusts);
        }
        setDetail(Detail.WIND, format.windSpeed(current.windSpeed), wind.length() == 0 ? null : wind.toString());
        ItemDetailBinding windTile = detailTiles.get(Detail.WIND.ordinal());
        if (current.windDirection != null) {
            windTile.direction.setVisibility(View.VISIBLE);
            // The arrow points where the wind is blowing to, i.e. away from its origin.
            windTile.direction.setRotation((current.windDirection + 180) % 360);
        } else {
            windTile.direction.setVisibility(View.GONE);
        }

        setDetail(Detail.PRESSURE, current.pressure > 0 ? format.pressure(current.pressure) : notAvailable, null);
        setDetail(Detail.VISIBILITY, current.visibility != null ? format.visibility(current.visibility) : notAvailable,
                null);
        setDetail(Detail.CLOUD_COVER, format.percent(current.cloudCover), null);
        setDetail(Detail.SUNRISE, current.sunrise > 0 ? format.time(current.sunrise, report.timezoneOffset)
                : notAvailable, null);
        setDetail(Detail.SUNSET, current.sunset > 0 ? format.time(current.sunset, report.timezoneOffset)
                : notAvailable, null);
    }

    private void setDetail(@NonNull Detail detail, @NonNull String value, @Nullable String supporting) {
        ItemDetailBinding tile = detailTiles.get(detail.ordinal());
        tile.value.setText(value);
        tile.supporting.setText(supporting);
        tile.supporting.setVisibility(supporting == null ? View.GONE : View.VISIBLE);
        String spoken = getString(R.string.detail_description, getString(detail.label), value);
        if (supporting != null) {
            spoken = getString(R.string.separator_dot, spoken, supporting);
        }
        tile.tile.setContentDescription(spoken);
    }
}
