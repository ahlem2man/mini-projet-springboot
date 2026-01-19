package com.example.agentiaservice.service;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.time.LocalDateTime;

/**
 * Service pour communiquer avec les serveurs MCP
 * Découvre et invoque les outils disponibles
 */
@Service
public class MCPToolService {
    
    private static final Logger log = LoggerFactory.getLogger(MCPToolService.class);

    private final RestTemplate restTemplate;
    private final ToolRegistry toolRegistry;
    private final ObjectMapper objectMapper;

    // Configuration des services MCP
    private static final Map<String, String> MCP_SERVICES = new HashMap<>();
    static {
        MCP_SERVICES.put("task-service", "http://localhost:9091");
        MCP_SERVICES.put("reminder-service", "http://localhost:9092");
    }

    public MCPToolService(RestTemplate restTemplate, ToolRegistry toolRegistry, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.toolRegistry = toolRegistry;
        this.objectMapper = objectMapper;
        initializeToolRegistry();
    }

    /**
     * Initialise le registre des outils disponibles
     */
    private void initializeToolRegistry() {
        log.info("🔧 Initialisation du registre des outils MCP...");

        // Outil 1: Créer une tâche
        ToolRegistry.ToolDefinition createTask = new ToolRegistry.ToolDefinition(
                "create_task",
                "Créer une nouvelle tâche",
                "Crée une tâche dans le système avec titre, description et priorité",
                "http://localhost:9091"
        );
        createTask.addParameter("title", new ToolRegistry.ParameterDefinition("string", "Titre de la tâche", true));
        createTask.addParameter("description", new ToolRegistry.ParameterDefinition("string", "Description détaillée", false));
        createTask.addParameter("priority", new ToolRegistry.ParameterDefinition("string", "HIGH, MEDIUM, LOW", false));
        createTask.addParameter("dueDate", new ToolRegistry.ParameterDefinition("string", "Date limite (yyyy-MM-dd)", false));

        toolRegistry.registerTool("create_task", createTask, this::callCreateTask);

        // Outil 2: Créer un rappel
        ToolRegistry.ToolDefinition createReminder = new ToolRegistry.ToolDefinition(
                "create_reminder",
                "Créer un rappel",
                "Crée un rappel pour une tâche existante",
                "http://localhost:9092"
        );
        createReminder.addParameter("taskId", new ToolRegistry.ParameterDefinition("number", "ID de la tâche", false));
        createReminder.addParameter("reminderTime", new ToolRegistry.ParameterDefinition("string", "Date/Heure du rappel (ISO ou yyyy-MM-ddTHH:mm)", false));
        createReminder.addParameter("message", new ToolRegistry.ParameterDefinition("string", "Message du rappel", false));
        // Compatibilité avec les commandes rapides: title/dueDate
        createReminder.addParameter("title", new ToolRegistry.ParameterDefinition("string", "Titre du rappel (alias de message)", false));
        createReminder.addParameter("dueDate", new ToolRegistry.ParameterDefinition("string", "Date/Heure du rappel (alias de reminderTime)", false));

        toolRegistry.registerTool("create_reminder", createReminder, this::callCreateReminder);

        // Outil 3: Lister les tâches
        ToolRegistry.ToolDefinition listTasks = new ToolRegistry.ToolDefinition(
                "list_tasks",
                "Lister les tâches",
                "Récupère la liste de toutes les tâches",
                "http://localhost:9091"
        );
        listTasks.addParameter("status", new ToolRegistry.ParameterDefinition("string", "TODO, IN_PROGRESS, DONE", false));

        toolRegistry.registerTool("list_tasks", listTasks, this::callListTasks);

        log.info("✅ {} outils disponibles: {}", toolRegistry.getToolIds().size(), toolRegistry.getToolIds());
    }

    /**
     * Appelle l'endpoint create_task du Task Service
     */
    private String callCreateTask(Map<String, Object> params) {
        try {
            log.debug("📤 Appel create_task avec params: {}", params);
            String title = (String) params.get("title");
            String description = (String) params.getOrDefault("description", "");
            String priority = (String) params.getOrDefault("priority", "MEDIUM");
            String dueDate = (String) params.getOrDefault("dueDate", "");

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("title", title);
            requestBody.put("description", description);
            requestBody.put("priority", priority);
            if (dueDate != null && !dueDate.isEmpty()) {
                requestBody.put("dueDate", dueDate);
            }

            String response = restTemplate.postForObject(
                    "http://localhost:9091/api/tasks",
                    requestBody,
                    String.class
            );
            log.info("✅ Tâche créée avec succès");
            return response;
        } catch (RestClientException e) {
            log.error("❌ Erreur lors de la création de tâche: {}", e.getMessage());
            return "Erreur: Impossible de créer la tâche. Service Task indisponible.";
        } catch (Exception e) {
            log.error("❌ Erreur inattendue: {}", e.getMessage());
            return "Erreur: " + e.getMessage();
        }
    }

    /**
     * Appelle l'endpoint create_reminder du Reminder Service
     */
    private String callCreateReminder(Map<String, Object> params) {
        try {
            log.debug("📤 Appel create_reminder avec params: {}", params);

            // taskId (optionnel)
            Long taskId = null;
            Object taskIdObj = params.get("taskId");
            if (taskIdObj != null) {
                try {
                    taskId = Long.parseLong(String.valueOf(taskIdObj));
                } catch (NumberFormatException nfe) {
                    log.warn("⚠️ taskId fourni invalide: {}", taskIdObj);
                }
            }

            // reminderTime ou dueDate (optionnel, valeur par défaut +1h)
            String reminderTime = null;
            Object reminderObj = params.get("reminderTime");
            if (reminderObj != null) {
                reminderTime = String.valueOf(reminderObj);
            } else if (params.get("dueDate") != null) {
                reminderTime = String.valueOf(params.get("dueDate"));
            } else {
                reminderTime = LocalDateTime.now().plusHours(1).toString();
            }

            // message ou title (optionnel, valeur par défaut)
            String message = null;
            Object messageObj = params.get("message");
            if (messageObj != null) {
                message = String.valueOf(messageObj);
            } else if (params.get("title") != null) {
                message = String.valueOf(params.get("title"));
            } else {
                message = "Rappel de tâche";
            }

            Map<String, Object> requestBody = new HashMap<>();
            if (taskId != null) {
                requestBody.put("taskId", taskId);
            }
            requestBody.put("reminderTime", reminderTime);
            requestBody.put("message", message);

            String response = restTemplate.postForObject(
                    "http://localhost:9092/api/reminders",
                    requestBody,
                    String.class
            );
            log.info("✅ Rappel créé avec succès");
            return response;
        } catch (RestClientException e) {
            log.error("❌ Erreur lors de la création de rappel: {}", e.getMessage());
            return "Erreur: Impossible de créer le rappel. Service Reminder indisponible.";
        } catch (Exception e) {
            log.error("❌ Erreur inattendue: {}", e.getMessage());
            return "Erreur: " + e.getMessage();
        }
    }

    /**
     * Appelle l'endpoint list_tasks du Task Service
     */
    private String callListTasks(Map<String, Object> params) {
        try {
            log.debug("📤 Appel list_tasks");
            String status = (String) params.getOrDefault("status", "");
            String url = "http://localhost:9091/api/tasks";
            if (status != null && !status.isEmpty()) {
                url += "?status=" + status;
            }

            String response = restTemplate.getForObject(url, String.class);
            log.info("✅ Tâches récupérées");
            return response;
        } catch (RestClientException e) {
            log.error("❌ Erreur lors de la récupération des tâches: {}", e.getMessage());
            return "Erreur: Impossible de récupérer les tâches.";
        }
    }

    /**
     * Retourne les outils formatés pour le ChatClient
     */
    public String getToolsAsJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("Outils disponibles via MCP:\n\n");
        
        for (ToolRegistry.ToolDefinition tool : toolRegistry.getAllTools()) {
            sb.append("🔧 ").append(tool.name).append(" (").append(tool.id).append(")\n");
            sb.append("   Description: ").append(tool.description).append("\n");
            if (!tool.parameters.isEmpty()) {
                sb.append("   Paramètres:\n");
                for (Map.Entry<String, ToolRegistry.ParameterDefinition> param : tool.parameters.entrySet()) {
                    sb.append("     - ").append(param.getKey()).append(" (").append(param.getValue().type).append(")")
                      .append(param.getValue().required ? " [REQUIS]" : "[OPTIONNEL]")
                      .append("\n");
                }
            }
            sb.append("\n");
        }
        
        return sb.toString();
    }

    /**
     * Exécute un outil enregistré
     */
    public String executeTool(String toolId, Map<String, Object> params) throws Exception {
        if (!toolRegistry.hasTool(toolId)) {
            throw new IllegalArgumentException("Outil non trouvé: " + toolId);
        }
        log.info("🚀 Exécution de l'outil: {}", toolId);
        return toolRegistry.executeTool(toolId, params);
    }

    /**
     * Récupère tous les outils enregistrés
     */
    public Collection<ToolRegistry.ToolDefinition> getAllTools() {
        return toolRegistry.getAllTools();
    }

    /**
     * Vérifie la disponibilité d'un service MCP
     */
    public boolean isServiceAvailable(String serviceId) {
        String serviceUrl = MCP_SERVICES.get(serviceId);
        if (serviceUrl == null) {
            return false;
        }
        try {
            restTemplate.getForObject(serviceUrl + "/health", String.class);
            return true;
        } catch (Exception e) {
            log.warn("⚠️ Service {} indisponible: {}", serviceId, e.getMessage());
            return false;
        }
    }
}
