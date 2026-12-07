package com.example.ridesync.tripservice.dto;

import com.example.ridesync.tripservice.entity.Trip;

public record TripMatchResponse(Trip trip, int matchScore) {
}
