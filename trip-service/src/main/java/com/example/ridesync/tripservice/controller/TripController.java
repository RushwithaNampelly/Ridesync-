package com.example.ridesync.tripservice.controller;

import com.example.ridesync.tripservice.client.UserClient;
import com.example.ridesync.tripservice.client.UserSummary;
import com.example.ridesync.tripservice.dto.TripCreateRequest;
import com.example.ridesync.tripservice.dto.TripMatchResponse;
import com.example.ridesync.tripservice.entity.Trip;
import com.example.ridesync.tripservice.service.TripMatchService;
import com.example.ridesync.tripservice.service.TripService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/trips")
public class TripController {
    private final TripService tripService;
    private final TripMatchService matchService;
    private final UserClient userClient;

    public TripController(TripService tripService, TripMatchService matchService, UserClient userClient) {
        this.tripService = tripService;
        this.matchService = matchService;
        this.userClient = userClient;
    }

    @PostMapping
    public ResponseEntity<Trip> create(@RequestHeader(value = "Authorization", required = false) String authorization,
                                       @RequestBody TripCreateRequest request) {
        UserSummary user = userClient.authenticate(authorization);
        return ResponseEntity.status(HttpStatus.CREATED).body(tripService.create(request, user.id()));
    }

    @GetMapping
    public List<Trip> list() { return tripService.list(); }

    @GetMapping("/mine")
    public List<Trip> mine(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return tripService.listMine(userClient.authenticate(authorization).id());
    }

    @GetMapping("/search")
    public List<Trip> search(@RequestParam String destination) {
        return tripService.searchByDestination(destination);
    }

    @GetMapping("/search/time")
    public List<Trip> searchByTime(@RequestParam String destination,
                                  @RequestParam LocalDateTime startTime,
                                  @RequestParam LocalDateTime endTime) {
        return tripService.searchByTime(destination, startTime, endTime);
    }

    @GetMapping("/search/available")
    public List<Trip> searchAvailable(@RequestParam String destination,
                                      @RequestParam LocalDateTime startTime,
                                      @RequestParam LocalDateTime endTime) {
        return tripService.searchAvailable(destination, startTime, endTime);
    }

    @GetMapping("/search/matching")
    public List<Trip> searchExact(@RequestParam String source,
                                  @RequestParam String destination,
                                  @RequestParam LocalDateTime startTime,
                                  @RequestParam LocalDateTime endTime) {
        return tripService.searchExact(source, destination, startTime, endTime);
    }

    @GetMapping("/{tripId}")
    public Trip get(@PathVariable Long tripId) { return tripService.get(tripId); }

    @PostMapping("/{tripId}/refresh-coordinates")
    public Trip refreshCoordinates(@PathVariable Long tripId,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return tripService.refreshCoordinates(tripId, userClient.authenticate(authorization).id());
    }

    @GetMapping("/{tripId}/matches")
    public List<TripMatchResponse> matches(@PathVariable Long tripId) {
        return matchService.findMatches(tripService.get(tripId));
    }
}
