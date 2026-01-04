package com.example.reminderservice.services;

import com.example.reminderservice.clients.TaskClient;
import com.example.reminderservice.entities.Reminder;
import com.example.reminderservice.repositories.ReminderRepository;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;

@Component
public class ReminderMcpTools { // Le nom ici doit correspondre au fichier

    @Autowired
    @Lazy
    private ReminderRepository reminderRepository;

    @Autowired
    private TaskClient taskClient;

    @Tool(name = "creer_rappel", description = "Crée un rappel pour une tâche spécifique")
    public String addReminder(
            @ToolParam(description = "Contenu du rappel") String text,
            @ToolParam(description = "ID de la tâche associée") Long taskId) {

        // Appel au Task-Service via Feign
        Object taskInfo = taskClient.getTaskById(taskId);

        Reminder reminder = new Reminder();
        reminder.setDescription(text);
        reminder.setTaskId(taskId);
        reminder.setReminderDate(LocalDateTime.now().plusDays(1));

        reminderRepository.save(reminder);

        return "Rappel enregistré ! Info tâche récupérée : " + taskInfo;
    }
}