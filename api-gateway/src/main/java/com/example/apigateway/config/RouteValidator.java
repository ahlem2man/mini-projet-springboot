package com.example.apigateway.config;

import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.function.Predicate;

@Component
public class RouteValidator {
    // Liste des URLs qui ne nécessitent PAS de token
    public static final List<String> openApiEndpoints = List.of(
            "/auth/login",
            "/eureka",
            "/api/agent/stream"  // SSE streaming - EventSource ne peut pas envoyer de headers
    );

    public Predicate<ServerHttpRequest> isSecured =
            request -> openApiEndpoints
                    .stream()
                    .noneMatch(uri -> request.getURI().getPath().contains(uri));
}