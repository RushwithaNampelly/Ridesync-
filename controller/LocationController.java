
package com.example.RideSync.controller;

import com.example.RideSync.dto.NominatimLocation;
import com.example.RideSync.service.LocationService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/locations")
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @GetMapping("/search")
    public List<NominatimLocation> searchLocation(
            @RequestParam String query) {

        return locationService.searchLocation(query);
    }
}
