package com.postit.service;

import java.util.Optional;

public interface ExifService {

    /**
     * Attempts to extract GPS coordinates from the given image bytes.
     *
     * @param imageBytes raw bytes of the uploaded image
     * @return Optional containing [latitude, longitude] if GPS EXIF data is present;
     *         empty Optional if no GPS metadata exists or parsing fails
     */
    Optional<double[]> extractGpsCoordinates(byte[] imageBytes);
}
