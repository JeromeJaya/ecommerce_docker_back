package com.backend.eccomerce_backend.controller;

import com.backend.eccomerce_backend.model.User;
import com.backend.eccomerce_backend.repository.UserRepository;
import com.backend.eccomerce_backend.service.JwtService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;
import java.util.Optional;
import java.util.HashMap;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired private UserRepository repo;
    @Autowired private PasswordEncoder encoder;
    @Autowired private JwtService jwtService;

    @PostMapping("/signup")
    public ResponseEntity<?> signup(@RequestBody User user) {
        // Validate input
        if (user.getEmail() == null || user.getEmail().trim().isEmpty()) {
            return ResponseEntity.status(400).body(Map.of("message", "Email is required"));
        }
        if (user.getPassword() == null || user.getPassword().trim().isEmpty()) {
            return ResponseEntity.status(400).body(Map.of("message", "Password is required"));
        }
        if (user.getName() == null || user.getName().trim().isEmpty()) {
            return ResponseEntity.status(400).body(Map.of("message", "Name is required"));
        }
        
        if (repo.findByEmail(user.getEmail()) != null) {
            return ResponseEntity.status(400).body(Map.of("message", "User already exists"));
        }
        user.setPassword(encoder.encode(user.getPassword()));
        repo.save(user);
        return ResponseEntity.ok(Map.of("message", "Signup successful"));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String,String> body) {

        User user = repo.findByEmail(body.get("email"));

        if (user == null || !encoder.matches(body.get("password"), user.getPassword())) {
            return ResponseEntity.status(401).body("Invalid Credentials");
        }

        String token = jwtService.generateToken(user.getEmail());

        ResponseCookie cookie = ResponseCookie.from("jwt", token)
                .httpOnly(true)
                .path("/")
                .maxAge(24*60*60)
                .build();

        // Return token in response body for localStorage storage
        Map<String, Object> response = Map.of(
            "token", token,
            "user", Map.of(
                "email", user.getEmail(),
                "name", user.getName()
            ),
            "message", "Login successful"
        );

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(response);
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(@CookieValue(name = "jwt", required = false) String token) {

        if (token == null) {
            return ResponseEntity.status(401).body("Not logged in");
        }

        String email = jwtService.extractEmail(token);

        User user = repo.findByEmail(email);

        return ResponseEntity.ok(user);
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout() {
        ResponseCookie cookie = ResponseCookie.from("jwt", "")
                .path("/")
                .maxAge(0)
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body("Logged out");
    }
}
