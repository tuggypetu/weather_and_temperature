package io.github.tuggypetu.weatherandtemperature;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;

import androidx.activity.EdgeToEdge;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import io.github.tuggypetu.weatherandtemperature.converter.ConverterFragment;
import io.github.tuggypetu.weatherandtemperature.databinding.ActivityMainBinding;
import io.github.tuggypetu.weatherandtemperature.settings.SettingsActivity;
import io.github.tuggypetu.weatherandtemperature.weather.ui.WeatherFragment;

/** Hosts the two tabs (weather and converter) behind a bottom navigation bar. */
public class MainActivity extends AppCompatActivity {

    static final String TAG_WEATHER = "weather";
    static final String TAG_CONVERTER = "converter";

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        EdgeToEdgeInsets.padForSystemBars(binding.appBar, true, true, true, false);
        EdgeToEdgeInsets.padForSystemBars(binding.fragmentContainer, true, false, true, false);
        // BottomNavigationView pads itself for the navigation bar.

        binding.toolbar.setOnMenuItemClickListener(this::onToolbarItemClicked);
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            showDestination(item.getItemId());
            return true;
        });
        binding.bottomNavigation.setOnItemReselectedListener(item -> {
            // Nothing to do: each tab is a single screen.
        });

        if (savedInstanceState == null) {
            showDestination(R.id.nav_weather);
        } else {
            // The fragments are restored already; the bottom bar's selection only later, so
            // read the current tab from the fragments.
            Fragment current = getSupportFragmentManager().getPrimaryNavigationFragment();
            updateTitle(current != null && TAG_CONVERTER.equals(current.getTag())
                    ? R.id.nav_converter : R.id.nav_weather);
        }
    }

    private boolean onToolbarItemClicked(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return false;
    }

    private void showDestination(@IdRes int itemId) {
        String tag = itemId == R.id.nav_converter ? TAG_CONVERTER : TAG_WEATHER;
        FragmentManager fragments = getSupportFragmentManager();
        FragmentTransaction transaction = fragments.beginTransaction().setReorderingAllowed(true);
        Fragment target = fragments.findFragmentByTag(tag);
        for (Fragment fragment : fragments.getFragments()) {
            if (fragment != target && !fragment.isHidden()) {
                transaction.hide(fragment);
            }
        }
        if (target == null) {
            target = TAG_CONVERTER.equals(tag) ? new ConverterFragment() : new WeatherFragment();
            transaction.add(R.id.fragment_container, target, tag);
        } else {
            transaction.show(target);
        }
        transaction.setPrimaryNavigationFragment(target);
        transaction.commitNow();
        updateTitle(itemId);
    }

    private void updateTitle(@IdRes int itemId) {
        binding.toolbar.setTitle(itemId == R.id.nav_converter ? R.string.title_converter : R.string.title_weather);
    }
}
