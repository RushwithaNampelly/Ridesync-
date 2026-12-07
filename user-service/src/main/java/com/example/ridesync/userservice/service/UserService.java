package com.example.ridesync.userservice.service;

import com.example.ridesync.userservice.dto.AuthResponse;
import com.example.ridesync.userservice.dto.LoginRequest;
import com.example.ridesync.userservice.dto.RegisterRequest;
import com.example.ridesync.userservice.dto.UserProfile;
import com.example.ridesync.userservice.entity.User;
import com.example.ridesync.userservice.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.util.Locale;

@Service
public class UserService {
    private final UserRepository repository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final TokenService tokenService;

    public UserService(UserRepository repository, TokenService tokenService) {
        this.repository = repository;
        this.tokenService = tokenService;
    }

    public AuthResponse register(RegisterRequest request) {
        if (request.name() == null || request.name().isBlank()
                || request.email() == null || !request.email().contains("@")
                || request.password() == null || request.password().length() < 8
                || request.password().length() > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Enter your name, a valid email, and a password between 8 and 72 characters");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (repository.findByEmailIgnoreCase(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That email is already registered");
        }

        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPhone(request.phone() == null ? null : request.phone().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user = repository.save(user);
        return new AuthResponse(tokenService.create(user.getId()), toProfile(user));
    }

    public AuthResponse login(LoginRequest request) {
        if (request.email() == null || request.password() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect");
        }
        User user = repository.findByEmailIgnoreCase(request.email().trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect"));
        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect");
        }
        return new AuthResponse(tokenService.create(user.getId()), toProfile(user));
    }

    public UserProfile currentUser(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue");
        }
        return getProfile(tokenService.verify(authorization.substring(7).trim()));
    }

    public UserProfile getProfile(Long id) {
        User user = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        return toProfile(user);
    }

    private UserProfile toProfile(User user) {
        return new UserProfile(user.getId(), user.getName(), user.getEmail(), user.getPhone());
    }
}
