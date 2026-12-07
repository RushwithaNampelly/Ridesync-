package com.example.ridesync.userservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TokenService {
    private static final String HEADER = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9";
    private static final Pattern CLAIMS = Pattern.compile("\\{\\\"sub\\\":(\\d+),\\\"exp\\\":(\\d+)\\}");
    private final byte[] secret;

    public TokenService(@Value("${ridesync.auth.token-secret:RideSync-local-development-secret-change-before-deployment}") String secret) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        if (this.secret.length < 32) throw new IllegalArgumentException("JWT secret must be at least 32 characters");
    }

    public String create(Long userId) {
        long expiresAt = Instant.now().plusSeconds(86_400).getEpochSecond();
        String payload = Base64.getUrlEncoder().withoutPadding().encodeToString(
                ("{\"sub\":" + userId + ",\"exp\":" + expiresAt + "}").getBytes(StandardCharsets.UTF_8));
        String unsigned = HEADER + "." + payload;
        try {
            String signature = Base64.getUrlEncoder().withoutPadding().encodeToString(sign(unsigned));
            return unsigned + "." + signature;
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Could not create sign-in token", exception);
        }
    }

    public Long verify(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3 || !HEADER.equals(parts[0])) throw new IllegalArgumentException();
            byte[] suppliedSignature = Base64.getUrlDecoder().decode(parts[2]);
            if (!MessageDigest.isEqual(sign(parts[0] + "." + parts[1]), suppliedSignature)) {
                throw new IllegalArgumentException();
            }
            String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
            Matcher claims = CLAIMS.matcher(payload);
            if (!claims.matches()) throw new IllegalArgumentException();
            long userId = Long.parseLong(claims.group(1));
            long expiresAt = Long.parseLong(claims.group(2));
            if (expiresAt <= Instant.now().getEpochSecond()) throw new IllegalArgumentException();
            return userId;
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Your session is invalid or expired");
        }
    }

    private byte[] sign(String value) throws GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
        return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
    }
}
