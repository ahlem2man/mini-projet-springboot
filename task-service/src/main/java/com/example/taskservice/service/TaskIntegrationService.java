package com.example.taskservice.service;

import com.example.taskservice.clients.ReminderClient;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;

/**
 * Service d'intégration qui appelle le Reminder Service via Feign
 * Utilise Resilience4j Circuit Breaker pour la résilience
 */
@Service
public class TaskIntegrationService {

    private final ReminderClient reminderClient;

    public TaskIntegrationService(ReminderClient reminderClient) {
        this.reminderClient = reminderClient;
    }

    @CircuitBreaker(name = "reminderService", fallbackMethod = "reminderFallback")
    public String createReminderForTask(Long taskId, String reminderText) {
        var req = new ReminderClient.CreateReminderRequest(taskId, reminderText);
        return reminderClient.createReminder(req);
    }

    // Méthode de fallback lorsque le circuit est ouvert
    public String reminderFallback(Long taskId, String reminderText, Throwable t) {
        return "[CIRCUIT-BREAKER] Impossible de contacter Reminder Service pour taskId=" + taskId + ". Raison: " + t.getMessage();
    }
}
