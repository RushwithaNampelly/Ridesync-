package com.example.ridesync.userservice.controller;

import com.example.ridesync.userservice.dto.AuthResponse;
import com.example.ridesync.userservice.dto.LoginRequest;
import com.example.ridesync.userservice.dto.RegisterRequest;
import com.example.ridesync.userservice.dto.UserProfile;
import com.example.ridesync.userservice.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.register(request));
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody LoginRequest request) {
        return service.login(request);
    }

    @GetMapping("/me")
    public UserProfile currentUser(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return service.currentUser(authorization);
    }

    @GetMapping("/{id}")
    public UserProfile get(@PathVariable Long id) {
        return service.getProfile(id);
    }
}
