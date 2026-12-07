package com.example.ridesync.tripservice.dto;

import java.time.LocalDateTime;

public record TripCreateRequest(String source, String destination, LocalDateTime departureTime, int availableSeats) {
}
