package io.github.tuggypetu.weatherandtemperature.settings;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.text.method.LinkMovementMethod;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.core.text.HtmlCompat;
import androidx.fragment.app.DialogFragment;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import io.github.tuggypetu.weatherandtemperature.AppContainer;
import io.github.tuggypetu.weatherandtemperature.BuildConfig;
import io.github.tuggypetu.weatherandtemperature.EdgeToEdgeInsets;
import io.github.tuggypetu.weatherandtemperature.Links;
import io.github.tuggypetu.weatherandtemperature.R;
import io.github.tuggypetu.weatherandtemperature.WeatherApp;
import io.github.tuggypetu.weatherandtemperature.weather.data.WeatherRepository;

/** The preference screen shown by {@link SettingsActivity}. */
public class SettingsFragment extends PreferenceFragmentCompat {

    static final String KEY_CLEAR_HISTORY = "clear_history";
    static final String KEY_PRIVACY_POLICY = "privacy_policy";
    static final String KEY_WEATHER_DATA = "weather_data";
    static final String KEY_LICENSES = "licenses";
    static final String KEY_SOURCE_CODE = "source_code";
    static final String KEY_VERSION = "version";

    private static final String TAG_DIALOG = "dialog";

    @Override
    public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
        setPreferencesFromResource(R.xml.preferences, rootKey);

        Preference theme = requirePreference(AppSettings.KEY_THEME);
        theme.setOnPreferenceChangeListener((preference, newValue) -> {
            AppSettings.applyTheme((String) newValue);
            return true;
        });
        onClick(KEY_CLEAR_HISTORY, () -> showDialog(new ClearHistoryDialog()));
        onClick(KEY_PRIVACY_POLICY, () -> showDialog(
                InfoDialog.newInstance(R.string.pref_privacy_policy, R.string.privacy_policy_message)));
        onClick(KEY_LICENSES, () -> showDialog(
                InfoDialog.newInstance(R.string.pref_licenses, R.string.licenses_message)));
        onClick(KEY_WEATHER_DATA, () -> Links.open(requireContext(), Links.OPENWEATHER));
        onClick(KEY_SOURCE_CODE, () -> Links.open(requireContext(), Links.SOURCE_CODE));
        requirePreference(KEY_VERSION).setSummary(BuildConfig.VERSION_NAME);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Let the list scroll behind the navigation bar, but keep its last item above it.
        RecyclerView list = getListView();
        list.setClipToPadding(false);
        EdgeToEdgeInsets.padForSystemBars(list, false, false, false, true);
    }

    @NonNull
    private Preference requirePreference(@NonNull String key) {
        Preference preference = findPreference(key);
        if (preference == null) {
            throw new IllegalStateException("Missing preference " + key);
        }
        return preference;
    }

    private void onClick(@NonNull String key, @NonNull Runnable action) {
        requirePreference(key).setOnPreferenceClickListener(preference -> {
            action.run();
            return true;
        });
    }

    private void showDialog(@NonNull DialogFragment dialog) {
        if (getChildFragmentManager().findFragmentByTag(TAG_DIALOG) == null) {
            dialog.show(getChildFragmentManager(), TAG_DIALOG);
        }
    }

    /** Asks before deleting the search history and the saved weather. */
    public static class ClearHistoryDialog extends DialogFragment {

        @NonNull
        @Override
        public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
            return new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.clear_history_title)
                    .setMessage(R.string.clear_history_message)
                    .setNegativeButton(R.string.action_cancel, null)
                    .setPositiveButton(R.string.action_clear, (dialog, which) -> clearHistory(requireContext()))
                    .create();
        }

        private static void clearHistory(@NonNull Context context) {
            AppContainer container = WeatherApp.from(context).getContainer();
            container.getSettings().clearHistory();
            WeatherRepository repository = container.getWeatherRepository();
            container.getBackgroundExecutor().execute(repository::clearCache);
            Toast.makeText(context.getApplicationContext(), R.string.history_cleared, Toast.LENGTH_SHORT).show();
        }
    }

    /** Shows a block of text with links, such as the privacy policy. */
    public static class InfoDialog extends DialogFragment {

        private static final String ARG_TITLE = "title";
        private static final String ARG_HTML = "html";

        @NonNull
        static InfoDialog newInstance(@StringRes int title, @StringRes int html) {
            Bundle args = new Bundle();
            args.putInt(ARG_TITLE, title);
            args.putInt(ARG_HTML, html);
            InfoDialog dialog = new InfoDialog();
            dialog.setArguments(args);
            return dialog;
        }

        @NonNull
        @Override
        public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
            Bundle args = requireArguments();
            CharSequence message = HtmlCompat.fromHtml(getString(args.getInt(ARG_HTML)).trim(),
                    HtmlCompat.FROM_HTML_MODE_LEGACY);
            AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(args.getInt(ARG_TITLE))
                    .setMessage(message)
                    .setPositiveButton(R.string.action_close, null)
                    .create();
            dialog.setOnShowListener(d -> {
                TextView text = dialog.findViewById(android.R.id.message);
                if (text != null) {
                    text.setMovementMethod(LinkMovementMethod.getInstance());
                }
            });
            return dialog;
        }
    }
}
