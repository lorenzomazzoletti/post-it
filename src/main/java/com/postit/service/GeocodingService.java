package com.postit.service;

public interface GeocodingService {

    /**
     * Reverse-geocodes coordinates to a place name using Nominatim.
     * Never throws — returns "this mysterious location" on any failure.
     *
     * @param latitude  decimal degrees latitude
     * @param longitude decimal degrees longitude
     * @return human-readable place name or "this mysterious location" on failure
     */
    String resolvePlaceName(double latitude, double longitude);
}
