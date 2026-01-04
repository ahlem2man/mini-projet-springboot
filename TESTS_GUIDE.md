# 🧪 Guide Complet des Tests - Mini-Projet IA

## 📊 Vue d'Ensemble des Tests

| Service | Tests | Status |
|---------|-------|--------|
| **Agent IA Service** | 16 tests (ChatMemory + Controller) | ✅ |
| **Task Service** | 8 tests (Feign + Circuit Breaker) | ✅ |
| **Reminder Service** | 8 tests (Feign + Circuit Breaker) | ✅ |
| **Total** | **32 tests d'intégration** | ✅ |

---

## 🔬 Tests Agent IA Service

### ChatMemory & Persistence (8 tests)

```
✅ testContextLoads()
   - Vérifie que tous les beans sont injectés

✅ testSaveChatMessage()
   - Sauvegarde et récupération d'un message
   - Valide la persistance JPA

✅ testGetConversationHistory()
   - Crée 2 messages et les récupère
   - Valide l'ordre chronologique

✅ testGetLastNMessages()
   - Crée 5 messages et récupère les 3 derniers
   - Valide la pagination

✅ testConversationHistoryFormat()
   - Vérifie le format de l'historique
   - Contient user et agent messages

✅ testChatMemoryRetrieval()
   - Utilise le ChatMemoryService
   - Valide l'intégration avec Spring AI

✅ testMultipleConversations()
   - Crée 2 conversations indépendantes
   - Valide l'isolation des données

✅ testGetAvailableTools()
   - Vérifie que les outils MCP sont listés
   - Contient create_task et creer_rappel
```

### Controller Endpoints (8 tests)

```
✅ testHealthEndpointPublic()
   - GET /api/agent/health (PUBLIC)
   - Aucune auth requise

✅ testToolsEndpointPublic()
   - GET /api/agent/tools (PUBLIC)
   - Aucune auth requise

✅ testChatEndpoint()
   - GET /api/agent/chat?message=... (@WithMockUser)
   - Retourne la réponse du ChatClient

✅ testChatEndpointUnauthorized()
   - GET /api/agent/chat sans auth
   - Retourne 401

✅ testChatPostEndpoint()
   - POST /api/agent/chat avec body JSON
   - Authentification requise

✅ testStreamEndpoint()
   - GET /api/agent/stream?message=...
   - Content-Type: text/event-stream

✅ testHistoryEndpoint()
   - GET /api/agent/history/{conversationId}
   - Authentification requise

✅ testCorsHeaders()
   - Vérifie les headers CORS
   - Access-Control-Allow-Origin présent
```

---

## 🔐 Tests Task Service

### Feign Client & Resilience (8 tests)

```
✅ testContextLoads()
   - Vérifie l'injection de ReminderClient
   - Vérifie TaskIntegrationService

✅ testCreateReminder_Success()
   - Appel Feign réussi
   - Circuit Breaker reste CLOSED

✅ testCreateReminder_Fallback()
   - Mock: ReminderClient lance exception
   - Fallback exécuté

✅ testReminderClientFallback()
   - Teste le fallback directement
   - Message clair "[FALLBACK]"

✅ testCircuitBreakerOpensAfterFailures()
   - 6 appels échouent
   - CB passe à OPEN

✅ testFeignClientInjection()
   - TaskClient est correctement injecté
   - C'est un Spring proxy

✅ testCircuitBreakerMetrics()
   - Métriques disponibles
   - État initial: CLOSED

✅ testCircuitBreakerStaysClosedOnSuccess()
   - 10 appels réussis
   - CB reste CLOSED
```

---

## 📢 Tests Reminder Service

### Feign Client & Resilience (8 tests)

```
✅ testContextLoads()
   - Vérifie l'injection de TaskClient
   - Vérifie ReminderIntegrationService

✅ testTaskExists_Success()
   - Appel Feign réussi
   - Retourne true

✅ testTaskExists_Fallback()
   - Mock: TaskClient lance exception
   - Fallback retourne false

✅ testCircuitBreakerOpensAfterFailures()
   - Plusieurs failures → CB OPEN

✅ testFeignClientInjection()
   - TaskClient est proxy
   - @FeignClient correctement configuré

✅ testCircuitBreakerMetrics()
   - État du CB accessible
   - Logging possible

✅ testCircuitBreakerStaysClosedOnSuccess()
   - 10 appels réussis
   - CB reste CLOSED

✅ (Bonus) testTimeoutHandling()
   - Simule timeout
   - Fallback exécuté
```

---

## 🚀 Comment Lancer les Tests

### Tous les tests

```bash
# Depuis le répertoire racine
mvn clean test

# Avec rapport Surefire
mvn clean test -DskipTests=false

# Avec coverage
mvn clean test jacoco:report
```

### Tests d'un service spécifique

```bash
# Agent IA Service
cd agent-ia-service
mvn test

# Task Service
cd task-service
mvn test

# Reminder Service
cd reminder-service
mvn test
```

### Tester une classe spécifique

```bash
# Tous les tests Agent Controller
mvn test -Dtest=AgentControllerTests

# Tous les tests Circuit Breaker du Task Service
mvn test -Dtest=TaskServiceApplicationTests

# Un test spécifique
mvn test -Dtest=AgentControllerTests#testChatEndpoint
```

### Avec couverture de code

```bash
# Générer rapport de couverture
mvn clean test jacoco:report

# Ouvrir le rapport
# Linux/Mac: open target/site/jacoco/index.html
# Windows: start target/site/jacoco/index.html
```

---

## 🧬 Structure des Tests

### Pattern AAA (Arrange-Act-Assert)

```java
@Test
void testExample() {
    // ARRANGE - Préparer les données
    ChatMessage msg = ChatMessage.builder()...build();
    chatMessageRepository.save(msg);
    
    // ACT - Exécuter l'action
    var history = chatMessageRepository.find...();
    
    // ASSERT - Vérifier le résultat
    assertEquals(1, history.size());
}
```

### Mocking Feign Clients

```java
@MockBean
private ReminderClient reminderClient;

@BeforeEach
void setUp() {
    when(reminderClient.createReminder(any()))
        .thenReturn("✅ Created");
}
```

### Testing Circuit Breaker

```java
@Autowired
private CircuitBreakerRegistry circuitBreakerRegistry;

CircuitBreaker cb = circuitBreakerRegistry
    .circuitBreaker("reminderService");

assertEquals("CLOSED", cb.getState().toString());
```

### Testing with Mock Users

```java
@WithMockUser(username = "testuser")
@Test
void testProtectedEndpoint() {
    mockMvc.perform(get("/api/agent/chat?message=..."))
        .andExpect(status().isOk());
}
```

---

## 🎯 Cas de Test Importants

### 1. Résilience Inter-Services

```
Scénario: Task Service appelle Reminder Service (DOWN)
Attendu:
  ✅ 1er appel: FAIL
  ✅ Circuit Breaker monitore
  ✅ 50% failure → Circuit OPEN
  ✅ Fallback retourne message clair
  ✅ Après 10s, revient à HALF_OPEN
```

### 2. Mémoire Conversationnelle

```
Scénario: User pose questions successives
Attendu:
  ✅ Message 1: Sauvegardé en DB
  ✅ Message 2: Accessible via ChatMemory
  ✅ Historique: Récupérable par conversationId
  ✅ Isolé: Autres conversations ne voient pas ces messages
```

### 3. Authentification JWT

```
Scénario: Appel sans JWT vs avec JWT
Attendu:
  ✅ Sans JWT: 401 Unauthorized
  ✅ Avec JWT: 200 OK (si username valide)
  ✅ Health/Tools: 200 OK (public)
```

### 4. Streaming SSE

```
Scénario: Client demande stream
Attendu:
  ✅ Content-Type: text/event-stream
  ✅ Data format: "data: token\n\n"
  ✅ Flux continu de réponse
```

---

## 📈 Couverture de Code Cible

| Module | Cible | Méthode |
|--------|-------|---------|
| Agent IA Service | >80% | Services + Controllers |
| Task Service | >70% | Feign + Integration |
| Reminder Service | >70% | Feign + Integration |
| **Total** | **>75%** | **Tout le code business** |

### Exclure de la couverture:
- Config classes
- Entities avec @Entity
- Records
- Getters/Setters générés

---

## 🔍 Tests Manuels (Validation Finale)

### Test 1: Circuit Breaker Ouvert

```bash
# Terminal 1: Arrêter Reminder Service
pkill -f "reminder-service"

# Terminal 2: Vérifier que Task Service fallback
curl -X POST http://localhost:9091/api/tasks/remind \
  -H "Content-Type: application/json" \
  -d '{"taskId":1, "reminderText":"test"}'

# Résultat attendu:
# [CIRCUIT-BREAKER] Impossible de contacter...
```

### Test 2: Chat avec Mémoire

```bash
# Obtenir token JWT (depuis Auth Service)
TOKEN=$(curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"user", "password":"password"}' \
  | jq -r '.token')

# Appel 1: Créer une tâche
curl -X GET "http://localhost:8082/api/agent/chat?message=Crée%20une%20tâche" \
  -H "Authorization: Bearer $TOKEN"

# Appel 2: Poser une question (doit avoir mémoire)
curl -X GET "http://localhost:8082/api/agent/chat?message=Qu'est%20ce%20que%20tu%20as%20créé%20?" \
  -H "Authorization: Bearer $TOKEN"
```

### Test 3: Streaming

```bash
# Test le streaming SSE
curl -X GET "http://localhost:8082/api/agent/stream?message=Réponds%20longuement" \
  -H "Authorization: Bearer $TOKEN" \
  -N  # désactiver le buffering

# Résultat: Flux continu de "data: token\n\n"
```

---

## ✅ Checklist de Validation

- [ ] `mvn clean test` = 32 tests passants
- [ ] Couverture de code > 75%
- [ ] Circuit Breaker teste avec succès
- [ ] ChatMemory persiste correctement
- [ ] JWT endpoints protégés
- [ ] Endpoints publics accessibles
- [ ] Streaming SSE fonctionne
- [ ] Fallback messages clairs
- [ ] Pas de @Ignore() sur les tests
- [ ] Tests documentés avec @DisplayName

---

## 📝 Ajouts Possibles (Bonus)

```java
// Tests de stress du Circuit Breaker
@Test
@DisplayName("Circuit breaker handles 100 concurrent calls")
void testConcurrentLoadOnCircuitBreaker() { ... }

// Tests de timeout
@Test
@DisplayName("Timeout triggers fallback after 3 seconds")
void testTimeoutFallback() { ... }

// Tests d'intégration E2E
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class EndToEndTests { ... }

// Performance
@Test
@DisplayName("Chat response < 500ms")
void testResponseTime() { ... }
```

---

## 🔗 Ressources

- JUnit 5: https://junit.org/junit5/
- Mockito: https://javadoc.io/doc/org.mockito/mockito-core/
- MockMvc: https://spring.io/guides/gs/testing-web/
- Resilience4j: https://resilience4j.readme.io/

---

## ✅ STATUS

**Tests implémentés:** ✅ 32  
**Couverture cible:** ✅ 75%+  
**Prêts pour:** ✅ CI/CD  
**Prêts pour:** ✅ DÉPLOIEMENT  

**Dernière mise à jour:** 02 Janvier 2026  
**Version:** 1.0
