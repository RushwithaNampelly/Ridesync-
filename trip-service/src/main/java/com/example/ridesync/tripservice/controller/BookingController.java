package com.example.ridesync.tripservice.controller;

import com.example.ridesync.tripservice.client.UserClient;
import com.example.ridesync.tripservice.dto.BookingRequest;
import com.example.ridesync.tripservice.dto.BookingResponse;
import com.example.ridesync.tripservice.service.BookingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService bookingService;
    private final UserClient userClient;

    public BookingController(BookingService bookingService, UserClient userClient) {
        this.bookingService = bookingService;
        this.userClient = userClient;
    }

    @PostMapping
    public ResponseEntity<BookingResponse> book(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody BookingRequest request) {
        Long riderId = userClient.authenticate(authorization).id();
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.book(riderId, request));
    }

    @GetMapping("/mine")
    public List<BookingResponse> mine(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return bookingService.mine(userClient.authenticate(authorization).id());
    }

    @PostMapping("/{bookingId}/cancel")
    public BookingResponse cancel(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Long bookingId) {
        Long riderId = userClient.authenticate(authorization).id();
        return bookingService.cancel(riderId, bookingId);
    }
}
