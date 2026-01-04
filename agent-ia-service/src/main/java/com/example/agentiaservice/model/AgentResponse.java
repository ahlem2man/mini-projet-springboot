package com.example.agentiaservice.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.ArrayList;
import java.util.List;

/**
 * DTO pour les réponses enrichies de l'agent avec historique des appels d'outils
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AgentResponse {
    private String message;
    private String conversationId;
    private List<ToolExecutionResult> toolExecutions;
    private int tokensUsed;
    private long responseTime;
    private boolean hasToolCalls;

    public AgentResponse() {
        this.toolExecutions = new ArrayList<>();
    }

    public AgentResponse(String message, String conversationId) {
        this.message = message;
        this.conversationId = conversationId;
        this.toolExecutions = new ArrayList<>();
    }

    // Getters and Setters
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getConversationId() { return conversationId; }
    public void setConversationId(String conversationId) { this.conversationId = conversationId; }

    public List<ToolExecutionResult> getToolExecutions() { return toolExecutions; }
    public void setToolExecutions(List<ToolExecutionResult> toolExecutions) { this.toolExecutions = toolExecutions; }

    public void addToolExecution(ToolExecutionResult result) {
        this.toolExecutions.add(result);
        this.hasToolCalls = true;
    }

    public int getTokensUsed() { return tokensUsed; }
    public void setTokensUsed(int tokensUsed) { this.tokensUsed = tokensUsed; }

    public long getResponseTime() { return responseTime; }
    public void setResponseTime(long responseTime) { this.responseTime = responseTime; }

    public boolean isHasToolCalls() { return hasToolCalls; }
    public void setHasToolCalls(boolean hasToolCalls) { this.hasToolCalls = hasToolCalls; }
}
