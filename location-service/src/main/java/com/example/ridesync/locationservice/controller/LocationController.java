package com.example.ridesync.locationservice.controller;

import com.example.ridesync.locationservice.dto.GeoPoint;
import com.example.ridesync.locationservice.dto.NominatimLocation;
import com.example.ridesync.locationservice.service.LocationService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/locations")
public class LocationController {
    private final LocationService service;

    public LocationController(LocationService service) { this.service = service; }

    @GetMapping("/search")
    public List<NominatimLocation> search(@RequestParam String query) { return service.search(query); }

    @GetMapping("/geocode")
    public GeoPoint geocode(@RequestParam String query) { return service.geocode(query); }
}
