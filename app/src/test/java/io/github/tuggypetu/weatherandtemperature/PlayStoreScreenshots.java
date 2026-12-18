package io.github.tuggypetu.weatherandtemperature;

import static org.junit.Assume.assumeTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;

import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.color.MaterialColors;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;

import io.github.tuggypetu.weatherandtemperature.settings.AppSettings;
import io.github.tuggypetu.weatherandtemperature.testing.FakeLocationProvider;
import io.github.tuggypetu.weatherandtemperature.testing.FakeWeatherRepository;
import io.github.tuggypetu.weatherandtemperature.testing.SampleWeather;
import io.github.tuggypetu.weatherandtemperature.testing.TestApp;
import io.github.tuggypetu.weatherandtemperature.weather.model.Place;
import io.github.tuggypetu.weatherandtemperature.weather.model.WeatherReport;

/**
 * Renders the phone screenshots for the Play Store listing (1080 x 1920 px) from the real
 * screens, with sample data. Skipped unless Gradle runs with {@code -PplayScreenshots}:
 * <pre>./gradlew testDebugUnitTest -PplayScreenshots --tests '*PlayStoreScreenshots*'</pre>
 * The images are written to app/screenshots.
 */
@RunWith(AndroidJUnit4.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
public class PlayStoreScreenshots {

    private static final boolean ENABLED = Boolean.getBoolean("playScreenshots");
    private static final File OUTPUT = new File(System.getProperty("playScreenshotsDir", "build/screenshots"));

    private FakeWeatherRepository repository;

    @Before
    public void setUp() {
        assumeTrue("Run Gradle with -PplayScreenshots to render the store screenshots", ENABLED);
        repository = new FakeWeatherRepository(SampleWeather.lisbonAfternoon());
        TestApp.install(repository, new FakeLocationProvider());
        TestApp.useMetricUnits();
        Settings.System.putString(TestApp.app().getContentResolver(), Settings.System.TIME_12_24, "24");
        AppSettings settings = TestApp.settings();
        for (Place place : new Place[]{SampleWeather.CAPE_TOWN, SampleWeather.NEW_YORK, SampleWeather.TOKYO,
                SampleWeather.LISBON}) {
            settings.addRecentPlace(place);
        }
    }

    @Test
    public void currentWeather() {
        showWeather(SampleWeather.lisbonAfternoon(), activity -> capture(activity, "1_weather.png"));
    }

    @Test
    public void forecast() {
        showWeather(SampleWeather.lisbonAfternoon(), activity -> {
            Fragment weather = activity.getSupportFragmentManager().findFragmentByTag(MainActivity.TAG_WEATHER);
            View root = weather.requireView();
            NestedScrollView scroll = root.findViewById(R.id.scroll_view);
            View dailyTitle = root.findViewById(R.id.daily_title);
            scroll.scrollTo(0, topWithin(dailyTitle, scroll) - dp(activity, 4));
            TestApp.idle();
            capture(activity, "2_forecast.png");
        });
    }

    @Test
    @Config(qualifiers = "+night")
    public void darkTheme() {
        showWeather(SampleWeather.tokyoNight(), activity -> capture(activity, "3_dark.png"));
    }

    @Test
    public void converter() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                BottomNavigationView navigation = activity.findViewById(R.id.bottom_navigation);
                navigation.setSelectedItemId(R.id.nav_converter);
            });
            scenario.onActivity(activity -> {
                MaterialButtonToggleGroup toggle = activity.findViewById(R.id.unit_toggle);
                toggle.check(R.id.unit_celsius);
                TextView input = activity.findViewById(R.id.input);
                input.setText("25");
            });
            TestApp.idle();
            scenario.onActivity(activity -> capture(activity, "4_converter.png"));
        }
    }

    private void showWeather(WeatherReport report, ActivityScenario.ActivityAction<MainActivity> action) {
        repository.report = report;
        TestApp.settings().setLastPlace(report.place);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            TestApp.idle();
            scenario.onActivity(action);
        }
    }

    private static int topWithin(View view, View ancestor) {
        int top = 0;
        View current = view;
        while (current != ancestor) {
            top += current.getTop();
            current = (View) current.getParent();
        }
        return top;
    }

    private static int dp(Activity activity, int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    /** Draws the whole window into a 24-bit PNG (the Play Console rejects images with alpha). */
    private static void capture(Activity activity, String name) {
        View root = activity.getWindow().getDecorView();
        Bitmap bitmap = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(MaterialColors.getColor(root, android.R.attr.colorBackground));
        root.draw(canvas);

        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int[] pixels = new int[width * height];
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height);
        try {
            if (!OUTPUT.isDirectory() && !OUTPUT.mkdirs()) {
                throw new IOException("Cannot create " + OUTPUT);
            }
            writeRgbPng(pixels, width, height, new File(OUTPUT, name));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** A minimal PNG encoder: 8-bit RGB, no alpha (java.awt is not available to Android tests). */
    private static void writeRgbPng(int[] argb, int width, int height, File file) throws IOException {
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        try (DeflaterOutputStream deflater = new DeflaterOutputStream(compressed,
                new Deflater(Deflater.BEST_COMPRESSION))) {
            byte[] row = new byte[1 + width * 3]; // filter type 0, then RGB triples
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int pixel = argb[y * width + x];
                    row[1 + x * 3] = (byte) (pixel >> 16);
                    row[2 + x * 3] = (byte) (pixel >> 8);
                    row[3 + x * 3] = (byte) pixel;
                }
                deflater.write(row);
            }
        }
        ByteBuffer header = ByteBuffer.allocate(13)
                .putInt(width).putInt(height)
                .put((byte) 8)   // bit depth
                .put((byte) 2)   // colour type: RGB
                .put((byte) 0).put((byte) 0).put((byte) 0);
        try (DataOutputStream out = new DataOutputStream(new FileOutputStream(file))) {
            out.write(new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});
            writeChunk(out, "IHDR", header.array());
            writeChunk(out, "IDAT", compressed.toByteArray());
            writeChunk(out, "IEND", new byte[0]);
        }
    }

    private static void writeChunk(DataOutputStream out, String type, byte[] data) throws IOException {
        byte[] typeBytes = type.getBytes(StandardCharsets.US_ASCII);
        CRC32 crc = new CRC32();
        crc.update(typeBytes);
        crc.update(data);
        out.writeInt(data.length);
        out.write(typeBytes);
        out.write(data);
        out.writeInt((int) crc.getValue());
    }
}
