package com.example.ridesync.tripservice.dto;

import com.example.ridesync.tripservice.entity.BookingStatus;
import java.time.LocalDateTime;

public record BookingResponse(Long id, Long tripId, String source, String destination,
                              LocalDateTime departureTime, int seats, LocalDateTime bookedAt,
                              BookingStatus status) {
}
