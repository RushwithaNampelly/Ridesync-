package com.example.RideSync.controller;
import com.example.RideSync.dto.TripMatchResponse;
import com.example.RideSync.entity.Trip;
import com.example.RideSync.service.TripMatchService;
import com.example.RideSync.service.TripService;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/trips")
public class TripController {
    private final TripService tripService;
    private final TripMatchService tripMatchService;
    public TripController(TripService tripService,TripMatchService tripMatchService){
        this.tripService = tripService;
        this.tripMatchService = tripMatchService;
    }
    @PostMapping
    public ResponseEntity<Trip> createTrip(@RequestBody Trip trip){
        Trip savedTrip = tripService.createTrip(trip);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedTrip);
    }
    @GetMapping
    public ResponseEntity<List<Trip>> getAllTrips(){
        return  ResponseEntity.ok(tripService.getAllTrips());
    }
    @GetMapping("/{tripId}")
    public ResponseEntity<Trip> getTrip(@PathVariable Long tripId) {
        return ResponseEntity.ok(tripService.getTripById(tripId));
    }
    @PostMapping("/{tripId}/refresh-coordinates")
    public ResponseEntity<Trip> refreshCoordinates(@PathVariable Long tripId) {
        return ResponseEntity.ok(tripService.refreshCoordinates(tripId));
    }
    @GetMapping("/search")
    public ResponseEntity<List<Trip>> searchTrips(@RequestParam String destination){
        return ResponseEntity.ok(tripService.searchByDestination(destination));
    }
    @GetMapping("/search/time")
    public ResponseEntity<List<Trip>> searchTrips(@RequestParam String destination,
            @RequestParam LocalDateTime startTime, @RequestParam LocalDateTime endTime){
        return ResponseEntity.ok(tripService.searchTrips(destination,startTime,endTime));
}
    @GetMapping("/search/available")
    public ResponseEntity<List<Trip>> searchAvailableSeats(@RequestParam String destination,
            @RequestParam LocalDateTime startTime, @RequestParam LocalDateTime endTime){
        return ResponseEntity.ok(tripService.findAvailableSeats(destination,startTime,endTime));
}
    @GetMapping("/search/matching")
    public ResponseEntity<List<Trip>> searchMatchingTrips(@RequestParam String source,
            @RequestParam String destination, @RequestParam LocalDateTime startTime,
            @RequestParam LocalDateTime endTime){
        return ResponseEntity.ok(tripService.searchMatchingTrips(source,destination,startTime,endTime));
}
@GetMapping("/{tripId}/matches")
    public  ResponseEntity<List<TripMatchResponse>> findMatches (
            @PathVariable Long tripId){
        Trip myTrip = tripService.getTripById(tripId);
        List<TripMatchResponse> matches = tripMatchService.findMatchingTrips(myTrip);
        return  ResponseEntity.ok(matches);
    }

}
