package io.github.tuggypetu.weatherandtemperature.weather.ui;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import io.github.tuggypetu.weatherandtemperature.R;
import io.github.tuggypetu.weatherandtemperature.weather.model.WeatherCondition;

/** Icons, names and backgrounds for each weather condition. */
final class ConditionStyle {

    private ConditionStyle() {
    }

    @DrawableRes
    static int icon(@NonNull WeatherCondition condition, boolean night) {
        switch (condition) {
            case CLEAR:
                return night ? R.drawable.ic_wx_clear_night : R.drawable.ic_wx_clear_day;
            case PARTLY_CLOUDY:
                return night ? R.drawable.ic_wx_partly_cloudy_night : R.drawable.ic_wx_partly_cloudy_day;
            case CLOUDY:
                return R.drawable.ic_wx_cloudy;
            case OVERCAST:
                return R.drawable.ic_wx_overcast;
            case FOG:
                return R.drawable.ic_wx_fog;
            case SHOWERS:
                return R.drawable.ic_wx_showers;
            case RAIN:
                return R.drawable.ic_wx_rain;
            case SNOW:
                return R.drawable.ic_wx_snow;
            case THUNDERSTORM:
            default:
                return R.drawable.ic_wx_thunderstorm;
        }
    }

    @StringRes
    static int name(@NonNull WeatherCondition condition) {
        switch (condition) {
            case CLEAR:
                return R.string.condition_clear;
            case PARTLY_CLOUDY:
                return R.string.condition_partly_cloudy;
            case CLOUDY:
                return R.string.condition_cloudy;
            case OVERCAST:
                return R.string.condition_overcast;
            case FOG:
                return R.string.condition_fog;
            case SHOWERS:
                return R.string.condition_showers;
            case RAIN:
                return R.string.condition_rain;
            case SNOW:
                return R.string.condition_snow;
            case THUNDERSTORM:
            default:
                return R.string.condition_thunderstorm;
        }
    }

    @DrawableRes
    static int heroBackground(@NonNull WeatherCondition condition, boolean night) {
        switch (condition) {
            case CLEAR:
                return night ? R.drawable.bg_hero_clear_night : R.drawable.bg_hero_clear_day;
            case PARTLY_CLOUDY:
            case CLOUDY:
            case OVERCAST:
                return night ? R.drawable.bg_hero_cloudy_night : R.drawable.bg_hero_cloudy_day;
            case FOG:
                return R.drawable.bg_hero_fog;
            case SHOWERS:
            case RAIN:
                return R.drawable.bg_hero_rain;
            case SNOW:
                return R.drawable.bg_hero_snow;
            case THUNDERSTORM:
            default:
                return R.drawable.bg_hero_thunderstorm;
        }
    }
}
