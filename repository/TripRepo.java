package com.example.RideSync.repository;

import com.example.RideSync.entity.Trip;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface TripRepo extends JpaRepository<Trip,Long> {
    List<Trip>findByDestinationIgnoreCase(String destination);
    List<Trip>findByDestinationIgnoreCaseAndDepartureTimeBetween(
            String Destination,
            LocalDateTime startTime,
            LocalDateTime endTime
    );
    List<Trip>findByDestinationIgnoreCaseAndDepartureTimeBetweenAndAvailableSeatsGreaterThan(
            String destination,
            LocalDateTime startTime,
            LocalDateTime endTime,
            int seats
    ) ;
    List<Trip>findBySourceIgnoreCaseAndDestinationIgnoreCaseAndDepartureTimeBetweenAndAvailableSeatsGreaterThan(
            String source,
            String destination,
            LocalDateTime startTime,
            LocalDateTime endTime,
            int seats
    );
}

