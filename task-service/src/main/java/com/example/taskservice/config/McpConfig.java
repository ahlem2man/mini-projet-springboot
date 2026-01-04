package com.example.taskservice.config;

import com.example.taskservice.web.TaskMcpTools;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class McpConfig {

    @Bean
    public ToolCallbackProvider taskToolsProvider(TaskMcpTools taskMcpTools) {
        // Enregistre explicitement les méthodes @Tool de votre classe
        return MethodToolCallbackProvider.builder()
                .toolObjects(taskMcpTools)
                .build();
    }
}