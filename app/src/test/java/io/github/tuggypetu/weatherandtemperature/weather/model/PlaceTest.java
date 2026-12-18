package io.github.tuggypetu.weatherandtemperature.weather.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PlaceTest {

    @Test
    public void displayNameIncludesTheCountryCode() {
        Place place = new Place(" Paris ", "fr", 48.8534, 2.3488);
        assertEquals("Paris", place.name);
        assertEquals("FR", place.countryCode);
        assertEquals("Paris, FR", place.getDisplayName());
    }

    @Test
    public void blankCountryIsDropped() {
        Place place = new Place("Paris", "  ", 48.8534, 2.3488);
        assertNull(place.countryCode);
        assertEquals("Paris", place.getDisplayName());
    }

    @Test
    public void unnamedPlaces() {
        Place place = new Place("", "FR", 48.8534, 2.3488);
        assertFalse(place.hasName());
        assertEquals("", place.getDisplayName());
    }

    @Test
    public void sameNameIgnoresCase() {
        Place paris = new Place("Paris", "FR", 48.8534, 2.3488);
        assertTrue(paris.isSameAs(new Place("paris", "fr", 48.85, 2.35)));
        assertFalse(paris.isSameAs(new Place("Paris", "US", 33.66, -95.55)));
        assertFalse(paris.isSameAs(null));
    }

    @Test
    public void survivesAJsonRoundTrip() throws Exception {
        Place place = new Place("São Paulo", "BR", -23.5475, -46.6361);
        assertEquals(place, Place.fromJson(place.toJson()));
        Place noCountry = new Place("Atlantis", null, 0, 0);
        assertEquals(noCountry, Place.fromJson(noCountry.toJson()));
    }
}
