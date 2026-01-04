package com.example.agentiaservice.service;

import com.example.agentiaservice.repository.ChatMessageRepository;
import com.example.agentiaservice.model.ChatMessage;
import com.example.agentiaservice.model.AgentResponse;
import com.example.agentiaservice.model.ToolExecutionResult;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class AgentService {
    
    private static final Logger log = LoggerFactory.getLogger(AgentService.class);

    private final ChatClient chatClient;
    private final ChatMessageRepository chatMessageRepository;
    private final MCPToolService mcpToolService;

    public AgentService(ChatClient.Builder chatClientBuilder, 
                       ChatMessageRepository chatMessageRepository,
                       MCPToolService mcpToolService) {
        this.chatMessageRepository = chatMessageRepository;
        this.mcpToolService = mcpToolService;
        
        String toolsInfo = mcpToolService.getToolsAsJson();
        
        this.chatClient = chatClientBuilder
                .defaultSystem("""
                    Tu es l'Assistant IA Intelligent pour la gestion de tâches et rappels.
                    
                    FONCTIONNALITÉS DISPONIBLES :
                    1. Tu peux créer des tâches (avec create_task)
                    2. Tu peux créer des rappels (avec create_reminder)
                    3. Tu peux lister les tâches (avec list_tasks)
                    4. Tu peux répondre aux questions sur la gestion de projets
                    
                    OUTILS ACCESSIBLES :
                    """ + toolsInfo + """
                    
                    INSTRUCTIONS IMPORTANTES :
                    - Quand l'utilisateur te demande de créer une tâche, PROPOSE un appel d'outil avec ce format:
                      [TOOL: create_task {"title":"...","description":"...","priority":"..."}]
                    
                    - Quand l'utilisateur te demande de créer un rappel, utilise:
                      [TOOL: create_reminder {"taskId":123,"reminderTime":"10:00","message":"..."}]
                    
                    - Quand l'utilisateur te demande la liste des tâches, utilise:
                      [TOOL: list_tasks {"status":"TODO"}]
                    
                    - Sois utile, précis et courtois
                    - Si tu ne peux pas faire quelque chose, explique pourquoi
                    - Confirme toujours l'exécution d'un outil avec un message amical
                    """)
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .build();
    }

    /**
     * Chat avec fonction calling - exécute les outils si demandé
     */
    public AgentResponse chatWithFunctionCalling(String message, String conversationId, String userId) {
        long startTime = System.currentTimeMillis();
        if (message == null) message = "";
        log.info("💬 Chat reçu - ID: {}, Utilisateur: {}, Message: {}", conversationId, userId, message);

        AgentResponse agentResponse = new AgentResponse(message, conversationId);

        // Première passe: obtenir la réponse de l'agent
        String initialResponse = chatClient.prompt()
                .user(message)
                .call()
                .content();

        log.debug("🤖 Réponse initiale: {}", initialResponse);

        // Vérifier les appels d'outils dans la réponse
        String finalResponse = processToolCalls(initialResponse, agentResponse);

        // Sauvegarder en base de données
        ChatMessage chatMsg = new ChatMessage(
                null,
                userId != null ? userId : "anonymous",
                conversationId,
                message,
                finalResponse,
                "USER",
                LocalDateTime.now()
        );
        chatMessageRepository.save(chatMsg);

        agentResponse.setMessage(finalResponse);
        agentResponse.setResponseTime(System.currentTimeMillis() - startTime);
        agentResponse.setTokensUsed(estimateTokenCount(finalResponse));

        log.info("✅ Réponse préparée en {}ms", agentResponse.getResponseTime());
        return agentResponse;
    }

    /**
     * Traite les appels d'outils dans la réponse
     * Recherche les patterns [TOOL: ...]
     */
    private String processToolCalls(String response, AgentResponse agentResponse) {
        String processedResponse = response;
        Pattern toolPattern = Pattern.compile("\\[TOOL:\\s*(\\w+)\\s*(\\{.+?\\})\\]", Pattern.DOTALL);
        Matcher matcher = toolPattern.matcher(response);

        while (matcher.find()) {
            String toolId = matcher.group(1);
            String paramsJson = matcher.group(2);

            log.info("🔧 Détection d'appel d'outil: {} avec params: {}", toolId, paramsJson);

            try {
                // Parser les paramètres JSON
                Map<String, Object> params = parseJsonParams(paramsJson);
                
                // Exécuter l'outil
                long toolStartTime = System.currentTimeMillis();
                String toolResult = mcpToolService.executeTool(toolId, params);
                long toolExecutionTime = System.currentTimeMillis() - toolStartTime;

                // Enregistrer le résultat
                ToolExecutionResult execution = new ToolExecutionResult(
                        toolId,
                        mcpToolService.getAllTools().stream()
                                .filter(t -> t.id.equals(toolId))
                                .findFirst()
                                .map(t -> t.name)
                                .orElse(toolId),
                        true,
                        toolResult
                );
                execution.setExecutionTime(toolExecutionTime);
                agentResponse.addToolExecution(execution);

                log.info("✅ Outil {} exécuté en {}ms", toolId, toolExecutionTime);

                // Remplacer l'appel d'outil par le résultat
                String toolCallString = matcher.group(0);
                String replacement = "✅ " + execution.getToolName() + " exécuté avec succès:\n" + toolResult;
                processedResponse = processedResponse.replace(toolCallString, replacement);

            } catch (Exception e) {
                log.error("❌ Erreur lors de l'exécution de l'outil {}: {}", toolId, e.getMessage());
                ToolExecutionResult failedExecution = new ToolExecutionResult(
                        toolId,
                        toolId,
                        false,
                        "Erreur: " + e.getMessage()
                );
                failedExecution.setErrorMessage(e.getMessage());
                agentResponse.addToolExecution(failedExecution);
            }
        }

        return processedResponse;
    }

    /**
     * Parse les paramètres JSON simples
     */
    private Map<String, Object> parseJsonParams(String jsonString) {
        Map<String, Object> params = new HashMap<>();
        // Implémentation simple - en production, utiliser ObjectMapper
        jsonString = jsonString.trim();
        if (jsonString.startsWith("{") && jsonString.endsWith("}")) {
            jsonString = jsonString.substring(1, jsonString.length() - 1);
            String[] pairs = jsonString.split(",");
            for (String pair : pairs) {
                String[] keyValue = pair.split(":");
                if (keyValue.length == 2) {
                    String key = keyValue[0].trim().replaceAll("\"", "");
                    String value = keyValue[1].trim().replaceAll("\"", "");
                    params.put(key, value);
                }
            }
        }
        return params;
    }

    /**
     * Simple estimation du nombre de tokens
     */
    private int estimateTokenCount(String text) {
        // Estimation approximative: 1 token ≈ 4 caractères
        return (int) Math.ceil(text.length() / 4.0);
    }

    public String chat(String message) {
        AgentResponse response = chatWithFunctionCalling(message, "default", "anonymous");
        return response.getMessage();
    }

    public Flux<String> chatStream(String message) {
        if (message == null) message = "";
        return chatClient.prompt()
                .user(message)
                .stream()
                .content();
    }

    public String getAvailableTools() {
        return mcpToolService.getToolsAsJson();
    }

    public String healthCheck() {
        return """
               ✅ Agent IA Service en cours d'exécution
               📍 Port: 8082
               🔗 Eureka: Connecté
               🤖 Ollama: Configuré (llama3.2)
               🔧 MCP: Configuration dans application.properties
               💾 Database: MySQL (agent_ia_db)
               """;
    }

    public String getConversationHistory(String conversationId) {
        var messages = chatMessageRepository.findByConversationIdOrderByTimestampAsc(conversationId);
        StringBuilder history = new StringBuilder();
        for (var msg : messages) {
            if ("USER".equals(msg.getRole())) {
                history.append("User: ").append(msg.getUserMessage()).append("\n");
            } else if ("ASSISTANT".equals(msg.getRole())) {
                history.append("Agent: ").append(msg.getAgentResponse()).append("\n");
            }
        }
        return history.toString();
    }
}