package com.example.ridesync.locationservice.service;

import com.example.ridesync.locationservice.dto.RouteResponse;
import tools.jackson.databind.JsonNode;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class RouteService {
    private final RestClient client;

    public RouteService() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(15000);
        client = RestClient.builder().baseUrl("https://router.project-osrm.org")
                .requestFactory(factory).build();
    }

    public RouteResponse calculate(double startLat, double startLon, double endLat, double endLon) {
        if (!valid(startLat, startLon) || !valid(endLat, endLon)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid latitude or longitude");
        }
        String path = String.format(Locale.ROOT,
                "/route/v1/driving/%f,%f;%f,%f?overview=full&geometries=geojson",
                startLon, startLat, endLon, endLat);
        try {
            JsonNode response = client.get().uri(URI.create(path)).retrieve().body(JsonNode.class);
            if (response == null || !"Ok".equals(response.path("code").asText())
                    || response.path("routes").isEmpty()) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "No driving route found");
            }
            JsonNode route = response.path("routes").get(0);
            List<List<Double>> coordinates = new ArrayList<>();
            for (JsonNode point : route.path("geometry").path("coordinates")) {
                if (point.size() >= 2) coordinates.add(List.of(point.get(0).asDouble(), point.get(1).asDouble()));
            }
            return new RouteResponse(route.path("distance").asDouble() / 1000.0,
                    route.path("duration").asDouble() / 60.0, coordinates);
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "The routing provider is unavailable", exception);
        }
    }

    private boolean valid(double latitude, double longitude) {
        return Double.isFinite(latitude) && Double.isFinite(longitude)
                && latitude >= -90 && latitude <= 90 && longitude >= -180 && longitude <= 180;
    }
}
