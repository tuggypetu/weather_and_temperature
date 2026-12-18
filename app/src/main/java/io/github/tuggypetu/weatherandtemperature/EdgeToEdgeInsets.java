package io.github.tuggypetu.weatherandtemperature;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/** Helpers for drawing edge to edge (enforced when targeting Android 15 and later). */
public final class EdgeToEdgeInsets {

    private EdgeToEdgeInsets() {
    }

    /**
     * Pads the view by the system bar and display cutout insets on the given sides, on top of
     * the padding it already has.
     */
    public static void padForSystemBars(@NonNull View view, boolean left, boolean top, boolean right,
                                        boolean bottom) {
        int startLeft = view.getPaddingLeft();
        int startTop = view.getPaddingTop();
        int startRight = view.getPaddingRight();
        int startBottom = view.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(
                    startLeft + (left ? bars.left : 0),
                    startTop + (top ? bars.top : 0),
                    startRight + (right ? bars.right : 0),
                    startBottom + (bottom ? bars.bottom : 0));
            return windowInsets;
        });
    }
}
