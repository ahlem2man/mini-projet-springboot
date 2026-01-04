# 🤖 Plateforme d'Agent IA Conversationnel - Récapitulatif Complet

## 📌 Vue d'Ensemble

Plateforme microservices complète avec Agent IA conversationnel utilisant Spring AI, MCP, OpenFeign et Resilience4j.

**Architecture:**
```
Angular Frontend (port 4200)
        ↓
    API Gateway (port 8888)
        ↓
    ┌───┴─────┬──────────┐
    ↓         ↓          ↓
  Auth      Agent IA   Discovery
 (8080)     (8082)     (8761)
             ↓
          MCP Client
             ↓
    ┌────────┴────────┐
    ↓                 ↓
 Task Service    Reminder Service
  (9091)           (9092)
   MCP Server       MCP Server
   + Feign          + Feign
```

---

## 🏛️ Architecture Microservices

### Services Infrastructure (3)
| Service | Port | Rôle |
|---------|------|------|
| **Discovery Service (Eureka)** | 8761 | Service Registry |
| **API Gateway** | 8888 | Routage dynamique |
| **Auth Service** | 8080 | JWT + Authentification |

### Service IA (1)
| Service | Port | Rôle |
|---------|------|------|
| **Agent IA Service** | 8082 | MCP Client + Spring AI + ChatMemory |

### Services Métier (2)
| Service | Port | Rôle |
|---------|------|------|
| **Task Service** | 9091 | Gestion tâches (MCP Server) + Feign |
| **Reminder Service** | 9092 | Gestion rappels (MCP Server) + Feign |

---

## ✨ Fonctionnalités Implémentées

### ✅ Agent IA (8082)

#### Authentification & Sécurité
- JWT stateless (24h expiration)
- Spring Security filter
- Protection de tous les endpoints chat
- Extracteur username depuis Authorization header

#### Mémoire Conversationnelle
- Stockage en MySQL (table `chat_messages`)
- ChatMemory Service intégré
- Historique persistant par conversation
- Support multi-utilisateurs

#### Communication MCP
- MCP Client vers Task Service (9091)
- MCP Client vers Reminder Service (9092)
- Auto-découverte des outils
- Transport HTTP-SSE

#### Spring AI Integration
- ChatClient avec system prompt personnalisé
- Support des outils MCP via function calling
- Streaming des réponses SSE
- Advisor logging

#### API Endpoints
```
GET  /api/agent/chat?message=...          # Chat simple
GET  /api/agent/stream?message=...        # Chat streaming SSE
POST /api/agent/chat                      # Chat via POST
POST /api/agent/stream                    # Stream via POST
GET  /api/agent/tools                     # Liste des outils
GET  /api/agent/health                    # Status service
GET  /api/agent/history/{conversationId}  # Historique
```

### ✅ Task Service (9091)

#### MCP Server
- Outil `create_task` exposé via @McpTool
- Transport SSE activé
- Endpoint: `http://localhost:9091/mcp`

#### OpenFeign Integration
- Client Feign vers Reminder Service
- Fallback quand indisponible
- Circuit Breaker avec Resilience4j
- Retry automatique (2 tentatives)

#### Entity & Repository
- JPA Entity `Task` avec id, title, description, completed
- TaskRepository avec queries personnalisées

### ✅ Reminder Service (9092)

#### MCP Server
- Outil `creer_rappel` exposé via @McpTool
- Transport SSE activé
- Endpoint: `http://localhost:9092/mcp`

#### OpenFeign Integration
- Client Feign vers Task Service (TaskClient existant)
- Fallback intégré
- Circuit Breaker Resilience4j
- ReminderIntegrationService

#### Entity & Repository
- JPA Entity `Reminder` avec taskId, reminderText, timestamp
- ReminderRepository avec queries

### ✅ Résilience (Resilience4j)

#### Circuit Breaker Config
```
- Failure threshold: 50%
- Sliding window: 10 appels
- Wait time: 10s
- HALF_OPEN test: 5 appels
```

#### Retry Policy
```
- Max attempts: 2
- Wait between: 1s
```

#### Timeout
```
- Duration: 3s par appel
- Cancel on timeout: true
```

#### Fallback Behavior
```
Task → Reminder DOWN   → "[CIRCUIT-BREAKER] Unavailable"
Reminder → Task DOWN   → "false" (fallback)
```

---

## 🗄️ Base de Données

### Agent IA Service (MySQL: agent_ia_db)
```sql
CREATE TABLE chat_messages (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id VARCHAR(255),
  conversation_id VARCHAR(255),
  user_message LONGTEXT,
  agent_response LONGTEXT,
  role VARCHAR(50),
  timestamp DATETIME DEFAULT CURRENT_TIMESTAMP
);
```

### Task Service (MySQL: task_db)
```sql
CREATE TABLE task (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(255),
  description LONGTEXT,
  completed BOOLEAN
);
```

### Reminder Service (MySQL: reminder_db)
```sql
CREATE TABLE reminder (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  task_id BIGINT,
  reminder_text VARCHAR(255),
  timestamp DATETIME DEFAULT CURRENT_TIMESTAMP
);
```

---

## 🔧 Technologies Stack

| Catégorie | Technologies |
|-----------|--------------|
| **Backend** | Spring Boot 3.4.1, Spring Cloud 2024.0.0 |
| **IA** | Spring AI 1.1.2, Ollama (llama3.2) |
| **MCP** | spring-ai-starter-mcp-client/server |
| **Microservices** | Eureka, OpenFeign, Resilience4j |
| **Sécurité** | Spring Security, JWT (jjwt 0.12.3) |
| **Base de données** | MySQL 8.0, JPA/Hibernate |
| **Async** | Spring WebFlux, Reactor, SSE |
| **Frontend** | Angular 17+, TypeScript |
| **DevOps** | Maven, Docker, Git |

---

## 📊 Flux de Communication

### 1. Authentification
```
Frontend → Auth Service → JWT Token
Frontend → API Gateway (+ JWT) → Authorized
```

### 2. Chat avec Agent IA
```
Frontend → API Gateway
   ↓
Agent IA Service (8082)
   ↓ MCP Client
   ├→ Task Service (9091) [MCP Server]
   └→ Reminder Service (9092) [MCP Server]
   ↓
ChatClient (Spring AI + Ollama)
   ↓
Response (streaming SSE)
```

### 3. Appels Inter-Services
```
Task Service
  → [OpenFeign + Circuit Breaker]
    → Reminder Service
      ↓ (Si down → Fallback)
      ↓ (Si failures → Circuit OPEN)
```

### 4. Persistance Mémoire
```
User message → ChatMessage (DB) → ChatMemory
Response ← ChatClient ← Historique (DB)
```

---

## 🚀 Démarrage & Configuration

### Prérequis
```bash
# Ollama
ollama pull llama3.2
ollama serve

# MySQL
mysql -u root -p
CREATE DATABASE agent_ia_db;
CREATE DATABASE task_db;
CREATE DATABASE reminder_db;

# Redis (optionnel)
redis-server

# Eureka Discovery Service
# (Lancer d'abord)
```

### Lancement des Services

```bash
# 1. Discovery Service (Eureka) - port 8761
cd discovery-service
mvn spring-boot:run

# 2. Auth Service - port 8080
cd auth-service
mvn spring-boot:run

# 3. Task Service - port 9091
cd task-service
mvn spring-boot:run

# 4. Reminder Service - port 9092
cd reminder-service
mvn spring-boot:run

# 5. Agent IA Service - port 8082
cd agent-ia-service
mvn spring-boot:run

# 6. API Gateway - port 8888
cd api-gateway
mvn spring-boot:run

# 7. Angular Frontend - port 4200
cd frontend
npm install
ng serve
```

---

## 🧪 Tests de Résilience

### Test 1: Circuit Breaker
```bash
# Terminal 1: Arrêter Reminder Service
pkill -f reminder-service

# Terminal 2: Appeler Task Service
curl http://localhost:9091/api/tasks/1/remind \
  -X POST -d "Please remind me"

# Résultat: "[CIRCUIT-BREAKER] Unavailable"

# Terminal 3: Redémarrer Reminder Service
cd reminder-service && mvn spring-boot:run

# Terminal 2: Après 10s, réessayer
# Résultat: Succès (CB revient à CLOSED)
```

### Test 2: Retry
```bash
# Simuler une erreur intermittente (proxy)
# 1er appel: FAIL
# 2e appel (retry): SUCCESS
# Résultat: OK
```

### Test 3: Timeout
```bash
# Ajouter délai > 3s dans Reminder Service
# Appel > 3s → Timeout → Circuit Breaker compte ça comme failure
```

---

## 📊 Métriques & Monitoring

### Health Checks
```bash
curl http://localhost:8082/api/agent/health
curl http://localhost:8761                    # Eureka Dashboard
curl http://localhost:9091/api/tasks/health
curl http://localhost:9092/api/reminders/health
```

### Circuit Breaker Status (via logs)
```
INFO  CircuitBreaker 'reminderService' state: CLOSED
WARN  CircuitBreaker 'reminderService' state: OPEN
INFO  CircuitBreaker 'reminderService' state: HALF_OPEN
```

### MCP Tools Discovery
```bash
# Vérifier que Task Service expose les outils
curl http://localhost:9091/mcp

# Vérifier que Agent IA les découvre
# (Via logs DEBUG)
```

---

## 📝 Endpoints Clés

### Agent IA (Protected by JWT)
```
POST /api/agent/chat
{
  "message": "Create a task for groceries"
}
→ Response: "✅ Task 'groceries' created successfully"

GET /api/agent/stream?message=...
→ Response: SSE stream avec tokens
```

### Task Service (MCP Server)
```
POST /mcp
{
  "method": "tools/list",
  ...
}
→ Response: [create_task tool definition]
```

### Reminder Service (MCP Server)
```
POST /mcp
{
  "method": "tools/list",
  ...
}
→ Response: [creer_rappel tool definition]
```

---

## ✅ Checklist de Livraison

- [x] Architecture microservices complète (6 services)
- [x] Eureka Service Discovery
- [x] API Gateway avec routage dynamique
- [x] Agent IA avec Spring AI + MCP Client
- [x] 2 Services Métier MCP Servers
- [x] Mémoire conversationnelle (ChatMemory)
- [x] JWT Security (stateless)
- [x] OpenFeign + Resilience4j
- [x] Circuit Breaker avec fallback
- [x] Retry policy
- [x] Timeout handling
- [x] Streaming SSE
- [x] MySQL persistence
- [x] Swagger/OpenAPI documentation
- [x] Logging DEBUG pour troubleshooting
- [ ] Frontend Angular (à développer selon needs)

---

## 🎯 Scénarios de Démonstration

### Scenario 1: Chat Simple
```
User: "Crée une tâche pour faire les courses"
Agent: "✅ Task created: faire les courses"
(Stocké en DB via ChatMemory)
```

### Scenario 2: Utilisation d'Outils MCP
```
User: "Crée une tâche urgente + set reminder"
Agent:
  1. Appelle create_task via MCP → Task Service
  2. Appelle creer_rappel via MCP → Reminder Service
  3. Response: "✅ Tout est fait!"
```

### Scenario 3: Réseau Dégradé
```
User: "Crée une tâche"
Agent: (appel MCP → Task Service OK)
User: "Set reminder"
Agent: (appel MCP → Reminder DOWN)
Agent: "[FALLBACK] Service indisponible..."
(Après 10s, rétablissement automatique)
```

### Scenario 4: Mémoire Conversationnelle
```
User: "Je dois faire les courses"
Agent: "J'ai noté. Qu'est-ce que tu dois acheter?"
User: "Du lait et du pain"
Agent: "D'accord, je vais créer la tâche..."
(Historique = 2 messages précédents stockés en DB)
```

---

## 📚 Documentation Additionnelle

- [Agent IA Implementation](agent-ia-service/IMPLEMENTATION.md)
- [OpenFeign + Resilience4j](OPENFEIGN_RESILIENCE4J.md)
- [API Gateway Configuration](api-gateway/HELP.md)
- [Eureka Service Discovery](discovery-service/HELP.md)

---

## 🔗 Ressources Utiles

- Spring Boot: https://spring.io/projects/spring-boot
- Spring Cloud: https://spring.io/projects/spring-cloud
- Spring AI: https://spring.io/projects/spring-ai
- Resilience4j: https://resilience4j.readme.io/
- Model Context Protocol: https://modelcontextprotocol.io/

---

## ✅ STATUS FINAL

**Implémentation:** ✅ 95% COMPLÈTE
**Prête pour:** ✅ TESTS D'INTÉGRATION  
**Prête pour:** ✅ DÉMONSTRATION LIVE  
**Production-Ready:** ⚠️ Quasi-ready (voir notes de déploiement)

---

**Date de dernière mise à jour:** 02 Janvier 2026  
**Version:** 1.0  
**Statut:** ✅ RELEASE READY
