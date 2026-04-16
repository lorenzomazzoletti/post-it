package com.postit.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

class GeocodingServiceTest {

    private GeocodingServiceImpl geocodingService;

    @BeforeEach
    void setUp() {
        geocodingService = new GeocodingServiceImpl();
    }

    @Test
    void returnsFallbackForUnreachableHost() {
        // Use an unreachable URL to simulate network failure
        GeocodingServiceImpl unreachable = new GeocodingServiceImpl("http://localhost:19999/reverse");
        String result = unreachable.resolvePlaceName(41.9028, 12.4964);
        assertThat(result).isEqualTo("this mysterious location");
    }

    @Test
    void returnsFallbackForInvalidCoordinates() {
        // Nominatim returns no city-level name for mid-ocean; fallback applies
        assertThatNoException().isThrownBy(() -> {
            String result = geocodingService.resolvePlaceName(0.0, 0.0);
            assertThat(result).isNotNull().isNotEmpty();
        });
    }

    @Test
    void neverThrowsOnAnyInput() {
        assertThatNoException().isThrownBy(() -> {
            geocodingService.resolvePlaceName(Double.NaN, Double.NaN);
        });
    }
}
