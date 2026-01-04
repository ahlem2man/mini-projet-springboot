package com.example.taskservice.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Feign client vers Reminder Service
 */
@FeignClient(name = "reminder-service", path = "/api/reminder", fallback = ReminderClientFallback.class)
public interface ReminderClient {

    record CreateReminderRequest(Long taskId, String reminderText) {}

    @PostMapping("/create")
    String createReminder(@RequestBody CreateReminderRequest request);
}
