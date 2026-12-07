package com.example.ridesync.locationservice.dto;

import java.util.List;

public record RouteResponse(double distanceKm, double durationMinutes, List<List<Double>> coordinates) {
}
