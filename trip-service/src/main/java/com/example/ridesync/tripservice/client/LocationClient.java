package com.example.ridesync.tripservice.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class LocationClient {
    private final RestClient client;

    public LocationClient(@Value("${ridesync.locations.url:http://localhost:8083}") String url) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(15000);
        this.client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    public GeoPoint geocode(String query) {
        try {
            GeoPoint point = client.get()
                    .uri(builder -> builder.path("/api/locations/geocode").queryParam("query", query).build())
                    .retrieve().body(GeoPoint.class);
            if (point == null || !Double.isFinite(point.latitude()) || !Double.isFinite(point.longitude())) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Location service returned invalid coordinates");
            }
            return point;
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The location service could not find the place or is unavailable", exception);
        }
    }
}
