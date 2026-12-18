package io.github.tuggypetu.weatherandtemperature.settings;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import io.github.tuggypetu.weatherandtemperature.EdgeToEdgeInsets;
import io.github.tuggypetu.weatherandtemperature.R;
import io.github.tuggypetu.weatherandtemperature.databinding.ActivitySettingsBinding;

/** Units, appearance, privacy and about. */
public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        ActivitySettingsBinding binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        EdgeToEdgeInsets.padForSystemBars(binding.appBar, true, true, true, false);
        EdgeToEdgeInsets.padForSystemBars(binding.settingsContainer, true, false, true, false);
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .setReorderingAllowed(true)
                    .replace(R.id.settings_container, new SettingsFragment())
                    .commit();
        }
    }
}
