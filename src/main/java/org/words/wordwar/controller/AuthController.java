package org.words.wordwar.controller;

import org.springframework.web.bind.annotation.*;
import org.words.wordwar.dto.LoginRequest;
import org.words.wordwar.service.AuthService;

import java.util.Map;

/**
 * Login. The token it returns goes on every other request as "Authorization: Bearer <token>",
 * and on the WebSocket's STOMP CONNECT frame.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Map<String, String> login(@RequestBody LoginRequest request) {
        return Map.of("token", authService.login(request.username()));
    }
}
