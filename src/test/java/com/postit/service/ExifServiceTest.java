package com.postit.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

class ExifServiceTest {

    private ExifServiceImpl exifService;

    @BeforeEach
    void setUp() {
        exifService = new ExifServiceImpl();
    }

    @Test
    void extractsGpsFromJpegWithGpsTags() throws Exception {
        byte[] imageBytes = loadFixture("fixtures/test-photo-gps.jpg");
        Optional<double[]> result = exifService.extractGpsCoordinates(imageBytes);
        // Fixture has Rome coords: 41.9028°N, 12.4964°E
        assertThat(result).isPresent();
        double[] coords = result.get();
        assertThat(coords[0]).isBetween(41.0, 43.0); // latitude range
        assertThat(coords[1]).isBetween(11.0, 14.0); // longitude range
    }

    @Test
    void returnsEmptyForJpegWithNoGpsTags() throws Exception {
        byte[] imageBytes = loadFixture("fixtures/test-photo-no-gps.jpg");
        Optional<double[]> result = exifService.extractGpsCoordinates(imageBytes);
        assertThat(result).isEmpty();
    }

    @Test
    void returnsEmptyWithoutThrowingForInvalidBytes() {
        byte[] garbage = new byte[]{0x00, 0x01, 0x02, 0x03};
        assertThatNoException().isThrownBy(() -> {
            Optional<double[]> result = exifService.extractGpsCoordinates(garbage);
            assertThat(result).isEmpty();
        });
    }

    @Test
    void returnsEmptyForPdfFile() throws Exception {
        byte[] pdfBytes = loadFixture("fixtures/test-document.pdf");
        assertThatNoException().isThrownBy(() -> {
            Optional<double[]> result = exifService.extractGpsCoordinates(pdfBytes);
            assertThat(result).isEmpty();
        });
    }

    private byte[] loadFixture(String name) throws IOException, URISyntaxException {
        return Files.readAllBytes(
            Path.of(getClass().getClassLoader().getResource(name).toURI())
        );
    }
}
