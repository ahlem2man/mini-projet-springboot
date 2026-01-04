package com.example.agentiaservice;

import com.example.agentiaservice.model.ChatMessage;
import com.example.agentiaservice.repository.ChatMessageRepository;
import com.example.agentiaservice.service.AgentService;
import com.example.agentiaservice.service.ChatMemoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests d'intégration pour Agent IA Service
 * Valide:
 * - Chat conversationnel
 * - ChatMemory avec persistance DB
 * - Historique des conversations
 */
@SpringBootTest
@DisplayName("Agent IA Service Integration Tests")
class AgentIaServiceApplicationTests {

    @Autowired
    private AgentService agentService;

    @Autowired
    private ChatMemoryService chatMemoryService;

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    private String testUserId = "test-user";
    private String conversationId;

    @BeforeEach
    void setUp() {
        // Nettoyer les messages précédents
        chatMessageRepository.deleteAll();
        conversationId = testUserId + "_" + System.currentTimeMillis();
    }

    @Test
    @DisplayName("Context loads successfully")
    void contextLoads() {
        assertNotNull(agentService);
        assertNotNull(chatMemoryService);
        assertNotNull(chatMessageRepository);
    }

    @Test
    @DisplayName("Save and retrieve chat message from database")
    void testSaveChatMessage() {
        // Arrange
        ChatMessage message = new ChatMessage(
                null,
                testUserId,
                conversationId,
                "Test message",
                "Test response",
                "ASSISTANT",
                LocalDateTime.now()
        );

        // Act
        ChatMessage saved = chatMessageRepository.save(message);

        // Assert
        assertNotNull(saved.getId());
        assertEquals(testUserId, saved.getUserId());
        assertEquals("Test message", saved.getUserMessage());
    }

    @Test
    @DisplayName("Retrieve conversation history by conversationId")
    void testGetConversationHistory() {
        // Arrange - créer plusieurs messages
        ChatMessage msg1 = new ChatMessage(
                null,
                testUserId,
                conversationId,
                "Question 1",
                "Réponse 1",
                "USER",
                LocalDateTime.now()
        );

        ChatMessage msg2 = new ChatMessage(
                null,
                testUserId,
                conversationId,
                "Question 2",
                "Réponse 2",
                "ASSISTANT",
                LocalDateTime.now()
        );

        chatMessageRepository.save(msg1);
        chatMessageRepository.save(msg2);

        // Act
        var history = chatMessageRepository.findByConversationIdOrderByTimestampAsc(conversationId);

        // Assert
        assertEquals(2, history.size());
        assertEquals("Question 1", history.get(0).getUserMessage());
        assertEquals("Question 2", history.get(1).getUserMessage());
    }

    @Test
    @DisplayName("Retrieve last N messages from conversation")
    void testGetLastNMessages() {
        // Arrange - créer 5 messages
        for (int i = 0; i < 5; i++) {
            ChatMessage msg = new ChatMessage(
                    null,
                    testUserId,
                    conversationId,
                    "Message " + i,
                    null,
                    "USER",
                    LocalDateTime.now()
            );
            chatMessageRepository.save(msg);
        }

        // Act
        var lastMessages = chatMessageRepository.findLastNMessagesByConversationId(conversationId, 3);

        // Assert
        assertEquals(3, lastMessages.size());
    }

    @Test
    @DisplayName("Conversation history shows user and agent messages")
    void testConversationHistoryFormat() {
        // Arrange
        ChatMessage userMsg = new ChatMessage(
                null,
                testUserId,
                conversationId,
                "Bonjour",
                null,
                "USER",
                LocalDateTime.now()
        );

        ChatMessage agentMsg = new ChatMessage(
                null,
                testUserId,
                conversationId,
                "Bonjour",
                "Bienvenue!",
                "ASSISTANT",
                LocalDateTime.now()
        );

        chatMessageRepository.save(userMsg);
        chatMessageRepository.save(agentMsg);

        // Act
        String history = agentService.getConversationHistory(conversationId);

        // Assert
        assertNotNull(history);
        assertTrue(history.contains("Bonjour"));
        assertTrue(history.contains("Bienvenue"));
    }

    @Test
    @DisplayName("ChatMemory retrieves messages correctly")
    void testChatMemoryRetrieval() {
        // Arrange
        ChatMessage msg = new ChatMessage(
                null,
                testUserId,
                conversationId,
                "Test message for memory",
                null,
                "USER",
                LocalDateTime.now()
        );
        chatMessageRepository.save(msg);

        // Act
        var messages = chatMemoryService.get(conversationId);

        // Assert
        assertNotNull(messages);
    }

    @Test
    @DisplayName("Multiple conversations are independent")
    void testMultipleConversations() {
        // Arrange
        String conversation1 = testUserId + "_conv1";
        String conversation2 = testUserId + "_conv2";

        ChatMessage msg1 = new ChatMessage(
                null,
                testUserId,
                conversation1,
                "Conversation 1",
                null,
                "USER",
                LocalDateTime.now()
        );

        ChatMessage msg2 = new ChatMessage(
                null,
                testUserId,
                conversation2,
                "Conversation 2",
                null,
                "USER",
                LocalDateTime.now()
        );

        chatMessageRepository.save(msg1);
        chatMessageRepository.save(msg2);

        // Act
        var history1 = chatMessageRepository.findByConversationIdOrderByTimestampAsc(conversation1);
        var history2 = chatMessageRepository.findByConversationIdOrderByTimestampAsc(conversation2);

        // Assert
        assertEquals(1, history1.size());
        assertEquals(1, history2.size());
        assertEquals("Conversation 1", history1.get(0).getUserMessage());
        assertEquals("Conversation 2", history2.get(0).getUserMessage());
    }

    @Test
    @DisplayName("Agent service health check")
    void testAgentHealthCheck() {
        // Act
        String healthStatus = agentService.healthCheck();

        // Assert
        assertNotNull(healthStatus);
        assertTrue(healthStatus.contains("Agent IA Service"));
        assertTrue(healthStatus.contains("8082"));
    }

    @Test
    @DisplayName("Get available tools returns non-empty list")
    void testGetAvailableTools() {
        // Act
        String tools = agentService.getAvailableTools();

        // Assert
        assertNotNull(tools);
        assertTrue(tools.contains("create_task"));
        assertTrue(tools.contains("creer_rappel"));
    }
}
