package com.example.agentiaservice.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.HashMap;
import java.util.Map;

/**
 * DTO pour les résultats d'exécution d'outils
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ToolExecutionResult {
    private String toolId;
    private String toolName;
    private boolean success;
    private String result;
    private String errorMessage;
    private Map<String, Object> metadata;
    private long executionTime;

    public ToolExecutionResult() {
        this.metadata = new HashMap<>();
    }

    public ToolExecutionResult(String toolId, String toolName, boolean success, String result) {
        this.toolId = toolId;
        this.toolName = toolName;
        this.success = success;
        this.result = result;
        this.metadata = new HashMap<>();
    }

    // Getters and Setters
    public String getToolId() { return toolId; }
    public void setToolId(String toolId) { this.toolId = toolId; }

    public String getToolName() { return toolName; }
    public void setToolName(String toolName) { this.toolName = toolName; }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public Map<String, Object> getMetadata() { return metadata; }
    public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }

    public long getExecutionTime() { return executionTime; }
    public void setExecutionTime(long executionTime) { this.executionTime = executionTime; }

    public void addMetadata(String key, Object value) {
        this.metadata.put(key, value);
    }
}
