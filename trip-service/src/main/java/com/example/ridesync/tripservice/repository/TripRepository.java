package com.example.ridesync.tripservice.repository;

import com.example.ridesync.tripservice.entity.Trip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface TripRepository extends JpaRepository<Trip, Long> {
    List<Trip> findByUserId(Long userId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Trip t where t.id = :id")
    java.util.Optional<Trip> findByIdForUpdate(@Param("id") Long id);
    List<Trip> findByDestinationIgnoreCase(String destination);
    List<Trip> findByDestinationIgnoreCaseAndDepartureTimeBetween(String destination, LocalDateTime start, LocalDateTime end);
    List<Trip> findByDestinationIgnoreCaseAndDepartureTimeBetweenAndAvailableSeatsGreaterThan(String destination, LocalDateTime start, LocalDateTime end, int seats);
    List<Trip> findBySourceIgnoreCaseAndDestinationIgnoreCaseAndDepartureTimeBetweenAndAvailableSeatsGreaterThan(String source, String destination, LocalDateTime start, LocalDateTime end, int seats);
}
