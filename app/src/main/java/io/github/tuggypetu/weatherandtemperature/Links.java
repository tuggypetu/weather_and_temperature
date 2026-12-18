package io.github.tuggypetu.weatherandtemperature;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import androidx.annotation.NonNull;

/** Opens web links in the user's browser. */
public final class Links {

    public static final String OPENWEATHER = "https://openweathermap.org/";
    public static final String SOURCE_CODE = "https://github.com/tuggypetu/weather_and_temperature";

    private Links() {
    }

    public static void open(@NonNull Context context, @NonNull String url) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        try {
            context.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, R.string.no_browser, Toast.LENGTH_SHORT).show();
        }
    }
}
