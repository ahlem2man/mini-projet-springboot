package com.example.taskservice.clients;

import org.springframework.stereotype.Component;

/**
 * Fallback Feign pour ReminderClient
 */
@Component
public class ReminderClientFallback implements ReminderClient {

    @Override
    public String createReminder(CreateReminderRequest request) {
        // Retourner un message clair quand Reminder Service est indisponible
        return "[FALLBACK] Reminder Service indisponible. Le rappel n'a pas été créé pour la tâche id=" + request.taskId() + ".";
    }
}
