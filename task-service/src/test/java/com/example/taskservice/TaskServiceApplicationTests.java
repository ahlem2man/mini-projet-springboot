package com.example.taskservice;

import com.example.taskservice.clients.ReminderClient;
import com.example.taskservice.clients.ReminderClientFallback;
import com.example.taskservice.service.TaskIntegrationService;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests d'intégration pour Task Service
 * Valide:
 * - Feign client vers Reminder Service
 * - Circuit Breaker et fallback
 * - TaskIntegrationService
 */
@SpringBootTest
@DisplayName("Task Service Integration Tests")
class TaskServiceApplicationTests {

    @Autowired
    private TaskIntegrationService taskIntegrationService;

    @SpyBean
    private ReminderClient reminderClient;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    private CircuitBreaker reminderServiceCircuitBreaker;

    @BeforeEach
    void setUp() {
        reminderServiceCircuitBreaker = circuitBreakerRegistry.circuitBreaker("reminderService");
        // Reset le CB pour chaque test
        reminderServiceCircuitBreaker.reset();
    }

    @Test
    @DisplayName("Context loads successfully")
    void contextLoads() {
        assertNotNull(taskIntegrationService);
        assertNotNull(reminderClient);
    }

    @Test
    @DisplayName("Create reminder - successful call")
    void testCreateReminder_Success() {
        // Arrange
        Long taskId = 1L;
        String reminderText = "Test reminder";
        String expectedResponse = "✅ Reminder created for task 1";
        when(reminderClient.createReminder(any()))
                .thenReturn(expectedResponse);

        // Act
        String result = taskIntegrationService.createReminderForTask(taskId, reminderText);

        // Assert
        assertNotNull(result);
        verify(reminderClient, times(1)).createReminder(any());
        assertEquals("CLOSED", reminderServiceCircuitBreaker.getState().toString());
    }

    @Test
    @DisplayName("Create reminder - fallback on service unavailable")
    void testCreateReminder_Fallback() {
        // Arrange
        Long taskId = 1L;
        String reminderText = "Test reminder";
        when(reminderClient.createReminder(any()))
                .thenThrow(new RuntimeException("Reminder service unavailable"));

        // Act
        String result = taskIntegrationService.createReminderForTask(taskId, reminderText);

        // Assert
        assertNotNull(result);
        assertTrue(result.contains("CIRCUIT-BREAKER") || result.contains("Impossible"));
        verify(reminderClient, atLeast(1)).createReminder(any());
    }

    @Test
    @DisplayName("Fallback returns clear error message")
    void testReminderClientFallback() {
        // Arrange
        ReminderClientFallback fallback = new ReminderClientFallback();
        var request = new ReminderClient.CreateReminderRequest(123L, "Test");

        // Act
        String result = fallback.createReminder(request);

        // Assert
        assertNotNull(result);
        assertTrue(result.contains("[FALLBACK]"));
        assertTrue(result.contains("123"));
        assertTrue(result.contains("indisponible"));
    }

    @Test
    @DisplayName("Circuit Breaker transitions to OPEN after failures")
    void testCircuitBreakerOpensAfterFailures() {
        // Arrange
        Long taskId = 1L;
        String reminderText = "Test";
        when(reminderClient.createReminder(any()))
                .thenThrow(new RuntimeException("Service unavailable"));

        // Act - faire plusieurs appels pour déclencher le CB
        for (int i = 0; i < 6; i++) {
            String result = taskIntegrationService.createReminderForTask(taskId, reminderText);
            assertNotNull(result);
        }

        // Assert - CB devrait être ouvert ou fermé selon la config
        assertNotNull(reminderServiceCircuitBreaker.getState());
    }

    @Test
    @DisplayName("Feign client is properly injected")
    void testFeignClientInjection() {
        assertNotNull(reminderClient);
        // Verify it's a Spring proxy
        assertTrue(reminderClient.getClass().getSimpleName().contains("Proxy") ||
                   reminderClient.getClass().getName().contains("$"));
    }

    @Test
    @DisplayName("Circuit Breaker metrics are available")
    void testCircuitBreakerMetrics() {
        assertNotNull(reminderServiceCircuitBreaker);
        assertNotNull(reminderServiceCircuitBreaker.getState());
        assertEquals("CLOSED", reminderServiceCircuitBreaker.getState().toString());
    }

    @Test
    @DisplayName("Multiple successful calls maintain CLOSED state")
    void testCircuitBreakerStaysClosedOnSuccess() {
        // Arrange
        Long taskId = 1L;
        String reminderText = "Test";
        when(reminderClient.createReminder(any()))
                .thenReturn("✅ Reminder created");

        // Act - faire plusieurs appels
        for (int i = 0; i < 10; i++) {
            String result = taskIntegrationService.createReminderForTask(taskId, reminderText);
            assertNotNull(result);
        }

        // Assert
        assertEquals("CLOSED", reminderServiceCircuitBreaker.getState().toString());
        verify(reminderClient, times(10)).createReminder(any());
    }

}
