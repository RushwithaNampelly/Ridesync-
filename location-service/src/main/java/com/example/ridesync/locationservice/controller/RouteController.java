package com.example.ridesync.locationservice.controller;

import com.example.ridesync.locationservice.dto.RouteResponse;
import com.example.ridesync.locationservice.service.RouteService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/routes")
public class RouteController {
    private final RouteService service;

    public RouteController(RouteService service) { this.service = service; }

    @GetMapping
    public RouteResponse route(@RequestParam double startLat, @RequestParam double startLon,
                               @RequestParam double endLat, @RequestParam double endLon) {
        return service.calculate(startLat, startLon, endLat, endLon);
    }
}
