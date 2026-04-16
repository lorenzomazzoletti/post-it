package com.postit.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Service
public class GeocodingServiceImpl implements GeocodingService {

    private static final String FALLBACK = "this mysterious location";
    private static final String DEFAULT_URL = "https://nominatim.openstreetmap.org/reverse";

    private final String nominatimBaseUrl;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public GeocodingServiceImpl() {
        this(DEFAULT_URL);
    }

    public GeocodingServiceImpl(String nominatimBaseUrl) {
        this.nominatimBaseUrl = nominatimBaseUrl;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public String resolvePlaceName(double latitude, double longitude) {
        if (Double.isNaN(latitude) || Double.isNaN(longitude)) {
            return FALLBACK;
        }
        try {
            String url = nominatimBaseUrl + "?lat=" + latitude + "&lon=" + longitude + "&format=json";
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("User-Agent", "post-it-demo/1.0")
                .timeout(Duration.ofSeconds(8))
                .GET()
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return FALLBACK;
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode address = root.path("address");

            for (String field : new String[]{"city", "town", "village", "county"}) {
                JsonNode node = address.path(field);
                if (!node.isMissingNode() && !node.asText().isBlank()) {
                    return node.asText();
                }
            }

            JsonNode displayName = root.path("display_name");
            if (!displayName.isMissingNode() && !displayName.asText().isBlank()) {
                return displayName.asText();
            }
            return FALLBACK;
        } catch (Exception e) {
            return FALLBACK;
        }
    }
}
