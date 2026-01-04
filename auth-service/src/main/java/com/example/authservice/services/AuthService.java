package com.example.authservice.services;

import com.example.authservice.config.JwtUtils;
import com.example.authservice.entities.User;
import com.example.authservice.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtUtils jwtUtils;

    public String login(String username, String password) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));

        // Vérification BCrypt (Point 4.1 du cahier des charges)
        if (passwordEncoder.matches(password, user.getPassword())) {
            // Génération Token 24h (Point 5.4)
            return jwtUtils.generateToken(user.getUsername(), user.getRoles());
        }
        throw new RuntimeException("Identifiants incorrects");
    }
}