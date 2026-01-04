package com.example.authservice.controllers;

import com.example.authservice.dto.*;
import com.example.authservice.services.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;


@CrossOrigin(origins = "http://localhost:4200")
@RestController
@RequestMapping("/auth")
public class AuthController {
    @Autowired
    private AuthService authService;

    // LE SEUL ENDPOINT REQUIS : Pour Angular et Postman
    @PostMapping("/login")
    public AuthResponse login(@RequestBody AuthRequest request) {
        String token = authService.login(request.username(), request.password());
        AuthResponse response = new AuthResponse();
        response.setToken(token);
        return response;
    }
}