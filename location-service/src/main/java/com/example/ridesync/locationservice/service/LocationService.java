package com.example.ridesync.locationservice.service;

import com.example.ridesync.locationservice.dto.GeoPoint;
import com.example.ridesync.locationservice.dto.NominatimLocation;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class LocationService {
    private static final long MIN_REQUEST_INTERVAL_NANOS = 1_000_000_000L;
    private static final long CACHE_TTL_MILLIS = 24L * 60 * 60 * 1000;
    private static final int MAX_CACHE_ENTRIES = 500;

    private final RestClient client;
    private final Map<String, CacheEntry> cache = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, CacheEntry> eldest) {
            return size() > MAX_CACHE_ENTRIES;
        }
    };
    private long lastRequestStartedAtNanos;

    public LocationService() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(15000);
        client = RestClient.builder()
                .baseUrl("https://nominatim.openstreetmap.org")
                .defaultHeader("User-Agent", "RideSync/1.0")
                .requestFactory(factory)
                .build();
    }

    public synchronized List<NominatimLocation> search(String query) {
        if (query == null || query.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "query cannot be empty");
        }
        String cleanedQuery = query.trim();
        String cacheKey = cleanedQuery.toLowerCase(Locale.ROOT);
        CacheEntry cached = cache.get(cacheKey);
        long nowMillis = System.currentTimeMillis();
        if (cached != null && cached.expiresAtMillis() > nowMillis) {
            return cached.results();
        }

        try {
            waitForRequestSlot();
            List<NominatimLocation> results = client.get()
                    .uri(builder -> builder.path("/search").queryParam("q", cleanedQuery)
                            .queryParam("format", "jsonv2").queryParam("limit", 5).build())
                    .retrieve().body(new ParameterizedTypeReference<>() { });
            List<NominatimLocation> safeResults = results == null ? List.of() : List.copyOf(results);
            if (!safeResults.isEmpty()) {
                cache.put(cacheKey, new CacheEntry(safeResults, System.currentTimeMillis() + CACHE_TTL_MILLIS));
            }
            return safeResults;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Geocoding request was interrupted", exception);
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "The geocoding provider is unavailable", exception);
        }
    }

    private void waitForRequestSlot() throws InterruptedException {
        long nowNanos = System.nanoTime();
        long waitNanos = MIN_REQUEST_INTERVAL_NANOS - (nowNanos - lastRequestStartedAtNanos);
        if (lastRequestStartedAtNanos != 0 && waitNanos > 0) {
            Thread.sleep((waitNanos + 999_999) / 1_000_000);
        }
        lastRequestStartedAtNanos = System.nanoTime();
    }

    private record CacheEntry(List<NominatimLocation> results, long expiresAtMillis) { }

    public GeoPoint geocode(String query) {
        List<NominatimLocation> results = search(query);
        if (results.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Could not find a location for: " + query);
        }
        try {
            double latitude = Double.parseDouble(results.get(0).getLat());
            double longitude = Double.parseDouble(results.get(0).getLon());
            if (!Double.isFinite(latitude) || !Double.isFinite(longitude)
                    || latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
                throw new NumberFormatException();
            }
            return new GeoPoint(latitude, longitude);
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Geocoding returned invalid coordinates", exception);
        }
    }
}
