package com.example.reminderservice.services;

import com.example.reminderservice.clients.TaskClient;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;

/**
 * Service d'intégration qui appelle le Task Service via Feign
 * Utilise Resilience4j Circuit Breaker pour la résilience
 */
@Service
public class ReminderIntegrationService {

    private final TaskClient taskClient;

    public ReminderIntegrationService(TaskClient taskClient) {
        this.taskClient = taskClient;
    }

    /**
     * Vérifie si une tâche existe via le Task Service
     * Utilise Circuit Breaker pour la résilience
     */
    @CircuitBreaker(name = "taskService", fallbackMethod = "taskExistsFallback")
    public Boolean taskExists(Long taskId) {
        return taskClient.getTaskById(taskId) != null;
    }

    /**
     * Méthode de fallback - retourne false quand Task Service est indisponible
     */
    public Boolean taskExistsFallback(Long taskId, Throwable t) {
        System.err.println("[CIRCUIT-BREAKER] Task Service indisponible pour taskId=" + taskId + ". Raison: " + t.getMessage());
        return false;
    }
}
