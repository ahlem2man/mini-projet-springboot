package com.example.apigateway.filter;

import com.example.apigateway.config.JwtUtils;
import com.example.apigateway.config.RouteValidator;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class AuthenticationFilter extends AbstractGatewayFilterFactory<AuthenticationFilter.Config> {

    @Autowired
    private RouteValidator validator;

    @Autowired
    private JwtUtils jwtUtils;

    public AuthenticationFilter() {
        super(Config.class);
    }

    public static class Config {
        // Vous pouvez ajouter des propriétés de configuration ici si nécessaire
    }

    @Override
    public GatewayFilter apply(Config config) {
        return ((exchange, chain) -> {
            ServerHttpRequest request = exchange.getRequest();

            // 1. GÉRER LE CORS (Preflight) - CORRECTIF AJOUTÉ
            // On laisse passer les requêtes OPTIONS sans vérifier le JWT
            if (request.getMethod().name().equals("OPTIONS")) {
                return chain.filter(exchange);
            }

            // 2. VÉRIFIER SI LA ROUTE EST SÉCURISÉE
            if (validator.isSecured.test(request)) {
                
                // Vérifier la présence du Header Authorization
                if (!request.getHeaders().containsKey(HttpHeaders.AUTHORIZATION)) {
                    return onError(exchange, "Header d'autorisation manquant", HttpStatus.UNAUTHORIZED);
                }

                String authHeader = request.getHeaders().get(HttpHeaders.AUTHORIZATION).get(0);
                
                // Extraire le token (supprimer "Bearer ")
                if (authHeader != null && authHeader.startsWith("Bearer ")) {
                    authHeader = authHeader.substring(7);
                } else {
                    return onError(exchange, "Format de token invalide", HttpStatus.UNAUTHORIZED);
                }

                try {
                    // 3. VALIDER LE TOKEN ET RÉCUPÉRER LES CLAIMS
                    Claims claims = jwtUtils.getClaims(authHeader);

                    // 4. PROPAGER L'IDENTITÉ DE L'UTILISATEUR
                    ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                            .header("loggedInUser", claims.getSubject())
                            .build();

                    return chain.filter(exchange.mutate().request(mutatedRequest).build());

                } catch (Exception e) {
                    return onError(exchange, "Token non autorisé ou expiré", HttpStatus.UNAUTHORIZED);
                }
            }
            
            return chain.filter(exchange);
        });
    }

    private Mono<Void> onError(ServerWebExchange exchange, String err, HttpStatus httpStatus) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(httpStatus);
        return response.setComplete();
    }
}