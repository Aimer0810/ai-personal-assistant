package com.aiassistant.controller;

import com.aiassistant.security.CurrentUser;
import com.aiassistant.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    private final CurrentUser currentUser;

    public AuthController(AuthService authService, CurrentUser currentUser) {
        this.authService = authService;
        this.currentUser = currentUser;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> body) {
        // Registration is closed unless ALLOW_REGISTRATION=true is set in the environment.
        if (!"true".equalsIgnoreCase(System.getenv("ALLOW_REGISTRATION"))) {
            return ResponseEntity.status(403).body(Map.of("error", "注册已关闭"));
        }
        try {
            return ResponseEntity.ok(authService.register(
                    body.get("username"), body.get("password"), body.get("nickname")));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(authService.login(body.get("username"), body.get("password")));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(401).body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/me")
    public Map<String, Object> me() {
        return Map.of("id", currentUser.requireId(), "username", currentUser.requireUsername());
    }
}
