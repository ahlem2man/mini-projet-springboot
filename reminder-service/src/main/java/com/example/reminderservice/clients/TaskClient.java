package com.example.reminderservice.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.stereotype.Component;

// 1. L'interface s'appelle TaskClient, donc le fichier DOIT être TaskClient.java
@FeignClient(name = "task-service", fallback = TaskClient.TaskFallback.class)
public interface TaskClient {

    @GetMapping("/tasks/{id}")
    Object getTaskById(@PathVariable("id") Long id);

    // 2. Le Fallback est une classe interne (static nested class)
    @Component
    class TaskFallback implements TaskClient {
        @Override
        public Object getTaskById(Long id) {
            return "Erreur : Le service Task (port 9091) est injoignable. Réponse du Fallback.";
        }
    }
}