package com.example.ridesync.tripservice.service;

import com.example.ridesync.tripservice.dto.BookingRequest;
import com.example.ridesync.tripservice.dto.BookingResponse;
import com.example.ridesync.tripservice.entity.Booking;
import com.example.ridesync.tripservice.entity.BookingStatus;
import com.example.ridesync.tripservice.entity.Trip;
import com.example.ridesync.tripservice.repository.BookingRepository;
import com.example.ridesync.tripservice.repository.TripRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class BookingService {
    private final BookingRepository bookingRepository;
    private final TripRepository tripRepository;

    public BookingService(BookingRepository bookingRepository, TripRepository tripRepository) {
        this.bookingRepository = bookingRepository;
        this.tripRepository = tripRepository;
    }

    @Transactional
    public BookingResponse book(Long riderId, BookingRequest request) {
        if (request.tripId() == null || request.seats() < 1 || request.seats() > 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a ride and choose 1 to 8 seats");
        }
        Trip trip = tripRepository.findByIdForUpdate(request.tripId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ride not found"));
        if (Objects.equals(trip.getUserId(), riderId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot book your own ride");
        }
        if (trip.getDepartureTime() == null || trip.getDepartureTime().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This ride has already departed");
        }
        if (trip.getAvailableSeats() < request.seats()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "There are not enough seats left");
        }

        trip.setAvailableSeats(trip.getAvailableSeats() - request.seats());
        tripRepository.save(trip);
        Booking booking = new Booking();
        booking.setTripId(trip.getId());
        booking.setRiderId(riderId);
        booking.setSeats(request.seats());
        booking.setBookedAt(LocalDateTime.now());
        booking.setStatus(BookingStatus.CONFIRMED);
        return toResponse(bookingRepository.save(booking), trip);
    }

    public List<BookingResponse> mine(Long riderId) {
        return bookingRepository.findByRiderIdOrderByBookedAtDesc(riderId).stream()
                .map(booking -> toResponse(booking, tripRepository.findById(booking.getTripId()).orElse(null)))
                .filter(response -> response != null)
                .toList();
    }

    @Transactional
    public BookingResponse cancel(Long riderId, Long bookingId) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
        if (!Objects.equals(booking.getRiderId(), riderId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only cancel your own booking");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This booking is already cancelled");
        }
        Trip trip = tripRepository.findByIdForUpdate(booking.getTripId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ride not found"));
        booking.setStatus(BookingStatus.CANCELLED);
        trip.setAvailableSeats(trip.getAvailableSeats() + booking.getSeats());
        tripRepository.save(trip);
        bookingRepository.save(booking);
        return toResponse(booking, trip);
    }

    private BookingResponse toResponse(Booking booking, Trip trip) {
        if (trip == null) return null;
        return new BookingResponse(booking.getId(), trip.getId(), trip.getSource(), trip.getDestination(),
                trip.getDepartureTime(), booking.getSeats(), booking.getBookedAt(), booking.getStatus());
    }
}
