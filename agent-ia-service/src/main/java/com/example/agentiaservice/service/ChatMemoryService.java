package com.example.agentiaservice.service;

import com.example.agentiaservice.model.ChatMessage;
import com.example.agentiaservice.repository.ChatMessageRepository;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Implémentation de ChatMemory basée sur la base de données
 * Stocke et récupère l'historique des conversations
 */
@Component
public class ChatMemoryService implements ChatMemory {
    
    private final ChatMessageRepository chatMessageRepository;
    
    public ChatMemoryService(ChatMessageRepository chatMessageRepository) {
        this.chatMessageRepository = chatMessageRepository;
    }
    
    /**
     * Ajoute un message à la mémoire
     */
    @Override
    public void add(String conversationId, List<Message> messages) {
        for (Message message : messages) {
            String role = message instanceof UserMessage ? "USER" : "ASSISTANT";
            String content = message.getText();
            String userId = extractUserIdFromConversationId(conversationId);
            
            ChatMessage chatMessage = new ChatMessage(
                null,
                userId,
                conversationId,
                role.equals("USER") ? content : null,
                role.equals("ASSISTANT") ? content : null,
                role,
                LocalDateTime.now()
            );
            
            chatMessageRepository.save(chatMessage);
        }
    }
    
    /**
     * Récupère les messages d'une conversation sans limite
     * Compatible avec Spring AI 1.1.2
     */
    @Override
    public List<Message> get(String conversationId) {
        List<ChatMessage> dbMessages = 
            chatMessageRepository.findByConversationIdOrderByTimestampAsc(conversationId);
        
        return dbMessages.stream()
            .map(this::convertToMessage)
            .collect(Collectors.toList());
    }
    
    /**
     * Récupère les derniers N messages d'une conversation
     */
    public List<Message> getLastN(String conversationId, int limit) {
        List<ChatMessage> dbMessages = 
            chatMessageRepository.findLastNMessagesByConversationId(conversationId, limit);
        
        return dbMessages.stream()
            .map(this::convertToMessage)
            .collect(Collectors.toList());
    }
    
    /**
     * Efface la mémoire d'une conversation
     */
    @Override
    public void clear(String conversationId) {
        var allMessages = chatMessageRepository.findByConversationIdOrderByTimestampAsc(conversationId);
        chatMessageRepository.deleteAll(allMessages);
    }
    
    /**
     * Convertit une ChatMessage en Message Spring AI
     */
    private Message convertToMessage(ChatMessage chatMessage) {
        if ("USER".equals(chatMessage.getRole())) {
            String msg = chatMessage.getUserMessage();
            return new UserMessage(msg != null ? msg : "");
        } else if ("ASSISTANT".equals(chatMessage.getRole())) {
            String response = chatMessage.getAgentResponse();
            return new AssistantMessage(response != null ? response : "");
        }
        String msg = chatMessage.getUserMessage();
        return new UserMessage(msg != null ? msg : "");
    }
    
    /**
     * Extrait l'userId depuis le conversationId
     * Format attendu: userId_timestampOuUUID
     */
    private String extractUserIdFromConversationId(String conversationId) {
        if (conversationId != null && conversationId.contains("_")) {
            return conversationId.split("_")[0];
        }
        return "anonymous";
    }
}