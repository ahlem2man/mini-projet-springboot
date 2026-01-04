package com.example.taskservice.web;

import com.example.taskservice.model.Task;
import com.example.taskservice.repository.TaskRepository;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@Component
public class TaskMcpTools {

    @Autowired
    @Lazy // Indispensable pour éviter le bug de "Bean not eligible"
    private TaskRepository taskRepository;

    @Tool(name = "create_task", description = "Permet de créer une nouvelle tâche dans la liste")
    public String createTask(
            @ToolParam(description = "Le titre court de la tâche") String title,
            @ToolParam(description = "Le détail complet de ce qu'il faut faire") String description) {

        Task task = new Task();
        task.setTitle(title);
        task.setDescription(description);
        task.setCompleted(false);

        taskRepository.save(task);

        return "Succès : La tâche '" + title + "' a été enregistrée en base de données.";
    }
}