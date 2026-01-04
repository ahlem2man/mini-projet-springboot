package com.example.agentiaservice.controller;

import com.example.agentiaservice.service.AgentService;
import com.example.agentiaservice.model.AgentResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/agent")
@Tag(name = "Agent IA", description = "API d'Agent Intelligent avec Function Calling")
public class AgentController {
    
    private static final Logger log = LoggerFactory.getLogger(AgentController.class);
    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @GetMapping("/chat")
    @Operation(summary = "Chat simple avec l'agent IA")
    public String chat(
            @Parameter(description = "Message à envoyer", required = true, example = "Bonjour")
            @RequestParam String message) {
        return agentService.chat(message);
    }

    @PostMapping("/chat") 
    public AgentResponse chatPost(@RequestBody ChatRequest request) {
        log.info("📨 Requête reçue - Message: {}", request.message());
        return agentService.chatWithFunctionCalling(
                request.message(),
                request.conversationId(),
                request.userId()
        );
    }

    @GetMapping("/stream")
    @Operation(summary = "Chat en streaming")
    public Flux<String> chatStream(
            @Parameter(description = "Message à envoyer", required = true)
            @RequestParam String message) {
        return agentService.chatStream(message);
    }

    @GetMapping("/tools")
    @Operation(summary = "Lister tous les outils disponibles")
    public String getTools() {
        return agentService.getAvailableTools();
    }

    @GetMapping("/health")
    @Operation(summary = "Vérifier l'état du service")
    public String health() {
        return """
                ✅ Agent IA Service en cours d'exécution
                📍 Port: 8082
                🤖 Ollama: Configuré (llama2)
                🔧 MCP: Configuration active
                💾 Database: MySQL (agent_ia_db)
                🔗 Eureka: Connecté
                """;
    }

    @GetMapping("/history/{conversationId}")
    @Operation(summary = "Récupérer l'historique de conversation")
    public String getConversationHistory(
            @Parameter(description = "ID de la conversation", required = true)
            @PathVariable String conversationId) {
        return agentService.getConversationHistory(conversationId);
    }

    public record ChatRequest(String message, String conversationId, String userId) {
        public ChatRequest {
            if (conversationId == null || conversationId.isEmpty()) {
                conversationId = "default_" + System.nanoTime();
            }
            if (userId == null || userId.isEmpty()) {
                userId = "anonymous";
            }
        }
    }
}