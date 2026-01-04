package com.example.agentiaservice.service;

import org.springframework.stereotype.Service;
import java.util.*;
import java.util.function.Function;

/**
 * Registre centralisé des outils disponibles via MCP
 * Permet la découverte automatique et l'invocation des outils
 */
@Service
public class ToolRegistry {

    private final Map<String, ToolDefinition> tools = new HashMap<>();
    private final Map<String, Function<Map<String, Object>, String>> toolHandlers = new HashMap<>();

    /**
     * Enregistre un nouvel outil disponible
     */
    public void registerTool(String toolId, ToolDefinition definition, 
                            Function<Map<String, Object>, String> handler) {
        tools.put(toolId, definition);
        toolHandlers.put(toolId, handler);
    }

    /**
     * Récupère la définition d'un outil
     */
    public ToolDefinition getTool(String toolId) {
        return tools.get(toolId);
    }

    /**
     * Exécute un outil avec les paramètres fournis
     */
    public String executeTool(String toolId, Map<String, Object> params) throws Exception {
        if (!toolHandlers.containsKey(toolId)) {
            throw new IllegalArgumentException("Outil non trouvé: " + toolId);
        }
        return toolHandlers.get(toolId).apply(params);
    }

    /**
     * Récupère tous les outils disponibles
     */
    public Collection<ToolDefinition> getAllTools() {
        return tools.values();
    }

    /**
     * Récupère tous les IDs d'outils
     */
    public Set<String> getToolIds() {
        return tools.keySet();
    }

    /**
     * Vérifie si un outil est disponible
     */
    public boolean hasTool(String toolId) {
        return tools.containsKey(toolId);
    }

    /**
     * Classe pour définir les métadonnées d'un outil
     */
    public static class ToolDefinition {
        public String id;
        public String name;
        public String description;
        public Map<String, ParameterDefinition> parameters;
        public String serviceUrl;
        public String servicePort;

        public ToolDefinition() {
            this.parameters = new HashMap<>();
        }

        public ToolDefinition(String id, String name, String description, String serviceUrl) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.serviceUrl = serviceUrl;
            this.parameters = new HashMap<>();
        }

        public void addParameter(String paramName, ParameterDefinition param) {
            this.parameters.put(paramName, param);
        }

        @Override
        public String toString() {
            return name + " - " + description;
        }
    }

    /**
     * Classe pour définir les paramètres d'un outil
     */
    public static class ParameterDefinition {
        public String type;      // string, number, boolean, object
        public String description;
        public boolean required;
        public Object defaultValue;

        public ParameterDefinition() {}

        public ParameterDefinition(String type, String description, boolean required) {
            this.type = type;
            this.description = description;
            this.required = required;
        }
    }
}
