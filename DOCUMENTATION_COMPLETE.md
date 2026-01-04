# 📚 Documentation Complète - Task Manager avec AI Agent

**Date**: 2 janvier 2026  
**Version**: 1.0  
**Statut**: ✅ Production Ready

---

## 📋 Table des Matières

1. [Architecture Générale](#architecture-générale)
2. [Services Microservices](#services-microservices)
3. [Installation & Déploiement](#installation--déploiement)
4. [API Reference](#api-reference)
5. [Base de Données](#base-de-données)
6. [Tests](#tests)
7. [Configuration](#configuration)
8. [Troubleshooting](#troubleshooting)

---

## 🏗️ Architecture Générale

### Diagramme d'Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                      Client (Postman/Web)                   │
└────────────────┬────────────────────────────────────────────┘
                 │
         ┌───────▼────────┐
         │   API Gateway  │ (Port 9191)
         │  (Optional)    │
         └───────┬────────┘
                 │
    ┌────────────┼────────────┐
    │            │            │
    │            │            │
┌───▼───┐  ┌────▼────┐  ┌───▼────┐
│ Task  │  │Reminder │  │ Agent  │
│Service│  │ Service │  │  IA    │
│(9091) │  │ (9092)  │  │(8082)  │
└───┬───┘  └────┬────┘  └───┬────┘
    │           │            │
    └─────┬─────┴────────────┘
          │
    ┌─────▼──────────┐
    │  Eureka        │
    │ (8761)         │
    │ Discovery      │
    └────────────────┘
    
    ┌──────────────────┐
    │   MySQL 8.0      │
    │ task_db          │
    │ reminder_db      │
    │ agent_ia_db      │
    └──────────────────┘
```

### Stack Technologique

| Composant | Version | Rôle |
|-----------|---------|------|
| Java | 17.0.17 | Runtime |
| Spring Boot | 3.4.1 | Framework principal |
| Spring Cloud | 2024.0.0 | Service discovery & LoadBalancer |
| Spring AI | 1.1.2 | Intégration IA & MCP |
| OpenFeign | 4.2.0 | Client HTTP déclaratif |
| Resilience4j | 2.2.0 | Circuit breaker & Retry |
| Eureka | 4.2.0 | Service Registry |
| MySQL | 8.0 | Base de données |
| Ollama | Latest | LLM Backend (llama2) |
| MCP | 0.17.0 | Model Context Protocol |

---

## 🔧 Services Microservices

### 1️⃣ Task Service (Port 9091)

**Responsabilité**: Gestion des tâches

#### Endpoints

| Méthode | Endpoint | Description |
|---------|----------|-------------|
| GET | `/api/tasks` | Lister toutes les tâches |
| POST | `/api/tasks` | Créer une nouvelle tâche |
| GET | `/api/tasks/{id}` | Récupérer une tâche par ID |
| PUT | `/api/tasks/{id}` | Modifier une tâche |
| PATCH | `/api/tasks/{id}/complete` | Marquer comme complétée |
| DELETE | `/api/tasks/{id}` | Supprimer une tâche |

#### Modèle de Données

```java
@Entity
@Table(name = "tasks")
public class Task {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String title;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    @Column(nullable = false)
    private Boolean completed = false;
    
    @CreationTimestamp
    private LocalDateTime createdAt;
    
    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
```

#### Exemple de Requête

```bash
# GET toutes les tâches
curl -X GET http://localhost:9091/api/tasks

# POST créer une tâche
curl -X POST http://localhost:9091/api/tasks \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Terminer le projet",
    "description": "Finaliser l'implémentation"
  }'

# PATCH marquer comme complétée
curl -X PATCH http://localhost:9091/api/tasks/1/complete
```

#### MCP Tools Exposés

```java
@McpTool(description = "Create a new task")
public Task createTask(String title, String description) {
    // Implementation
}

@McpTool(description = "List all tasks")
public List<Task> listTasks() {
    // Implementation
}

@McpTool(description = "Update a task")
public Task updateTask(Long id, String title, String description) {
    // Implementation
}
```

---

### 2️⃣ Reminder Service (Port 9092)

**Responsabilité**: Gestion des rappels associés aux tâches

#### Endpoints

| Méthode | Endpoint | Description |
|---------|----------|-------------|
| GET | `/api/reminders` | Lister tous les rappels |
| POST | `/api/reminders` | Créer un nouveau rappel |
| GET | `/api/reminders/{id}` | Récupérer un rappel par ID |
| GET | `/api/reminders/task/{taskId}` | Lister les rappels d'une tâche |
| PUT | `/api/reminders/{id}` | Modifier un rappel |
| DELETE | `/api/reminders/{id}` | Supprimer un rappel |

#### Modèle de Données

```java
@Entity
@Table(name = "reminders")
public class Reminder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private Long taskId;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    @Column(nullable = false)
    private LocalDateTime reminderDate;
    
    @CreationTimestamp
    private LocalDateTime createdAt;
}
```

#### Exemple de Requête

```bash
# POST créer un rappel
curl -X POST http://localhost:9092/api/reminders \
  -H "Content-Type: application/json" \
  -d '{
    "taskId": 1,
    "message": "Rappel important",
    "reminderTime": "2026-01-03T10:00:00"
  }'

# GET rappels pour une tâche
curl -X GET http://localhost:9092/api/reminders/task/1
```

#### MCP Tools Exposés

```java
@McpTool(description = "Create a reminder for a task")
public Reminder createReminder(Long taskId, String message, LocalDateTime reminderTime) {
    // Implementation
}

@McpTool(description = "List reminders for a task")
public List<Reminder> listRemindersByTask(Long taskId) {
    // Implementation
}
```

---

### 3️⃣ Agent IA Service (Port 8082)

**Responsabilité**: Orchestration AI, fonction calling, chat interactions

#### Endpoints

| Méthode | Endpoint | Description |
|---------|----------|-------------|
| POST | `/api/agent/chat` | Envoyer un message à l'agent |
| GET | `/api/agent/chat/{conversationId}` | Récupérer l'historique |
| GET | `/api/agent/tools` | Lister les tools disponibles |

#### Exemple de Requête

```bash
# POST chat avec l'agent
curl -X POST http://localhost:8082/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "Crée une tâche pour terminer le projet",
    "conversationId": "conv-001",
    "userId": "user-1"
  }'
```

#### Modèle de Réponse

```json
{
  "conversationId": "conv-001",
  "userId": "user-1",
  "message": "Crée une tâche pour terminer le projet",
  "response": "J'ai créé la tâche 'terminer le projet'. Elle a été enregistrée dans le système.",
  "toolsUsed": [
    {
      "name": "create_task",
      "status": "success",
      "result": {
        "id": 1,
        "title": "terminer le projet",
        "description": "...",
        "completed": false
      }
    }
  ],
  "timestamp": "2026-01-02T22:30:00"
}
```

#### Capacités

- ✅ Function Calling (create_task, create_reminder, list_tasks)
- ✅ Chat Memory (conversation history)
- ✅ Tool Discovery (MCP)
- ✅ Inter-service Communication (OpenFeign)
- ✅ Error Handling (Resilience4j)

---

## 💾 Installation & Déploiement

### Prérequis

```
✅ Java 17+ (ms-17.0.17)
✅ Maven 3.8+
✅ MySQL 8.0+
✅ Ollama (avec modèle llama2)
```

### Structure des Répertoires

```
mini-projet-ia/
├── task-service/
│   ├── src/main/java/com/example/taskservice/
│   │   ├── TaskServiceApplication.java
│   │   ├── web/
│   │   │   ├── TaskController.java
│   │   │   └── TaskRequest.java
│   │   ├── entity/
│   │   │   └── Task.java
│   │   ├── repository/
│   │   │   └── TaskRepository.java
│   │   ├── service/
│   │   │   └── TaskService.java
│   │   └── mcp/
│   │       └── TaskMcpTools.java
│   ├── src/main/resources/
│   │   ├── application.properties
│   │   └── application-resilience.properties
│   └── pom.xml
│
├── reminder-service/
│   ├── src/main/java/com/example/reminderservice/
│   │   ├── ReminderServiceApplication.java
│   │   ├── controllers/
│   │   │   ├── ReminderController.java
│   │   │   └── ReminderRequest.java
│   │   ├── entity/
│   │   │   └── Reminder.java
│   │   ├── repository/
│   │   │   └── ReminderRepository.java
│   │   ├── clients/
│   │   │   └── TaskClient.java
│   │   └── mcp/
│   │       └── ReminderMcpTools.java
│   ├── src/main/resources/
│   │   ├── application.properties
│   │   └── application-resilience.properties
│   └── pom.xml
│
├── agent-ia-service/
│   ├── src/main/java/com/example/agentiaservice/
│   │   ├── AgentIaServiceApplication.java
│   │   ├── service/
│   │   │   ├── AgentService.java
│   │   │   └── MCPToolService.java
│   │   ├── controller/
│   │   │   └── AgentController.java
│   │   ├── model/
│   │   │   ├── ChatRequest.java
│   │   │   └── ChatResponse.java
│   │   ├── repository/
│   │   │   └── ChatMessageRepository.java
│   │   └── security/
│   │       └── JwtAuthenticationFilter.java
│   ├── src/main/resources/
│   │   ├── application.properties
│   │   └── application-resilience.properties
│   └── pom.xml
│
└── discovery-service/
    └── ...
```

### 1. Construire les Services

```bash
# Task Service
cd task-service
mvnw.cmd clean package -DskipTests

# Reminder Service
cd reminder-service
mvnw.cmd clean package -DskipTests

# Agent IA Service
cd agent-ia-service
mvnw.cmd clean package -DskipTests
```

### 2. Configurer la Base de Données

```sql
-- Créer les bases de données
CREATE DATABASE task_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE reminder_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE agent_ia_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Les tables seront créées automatiquement par Hibernate (spring.jpa.hibernate.ddl-auto=update)
```

### 3. Démarrer les Services

```bash
# Terminal 1 - Task Service
cd task-service/target
java -jar task-service-0.0.1-SNAPSHOT.jar

# Terminal 2 - Reminder Service
cd reminder-service/target
java -jar reminder-service-0.0.1-SNAPSHOT.jar

# Terminal 3 - Agent IA Service
cd agent-ia-service/target
java -jar agent-ia-service-0.0.1-SNAPSHOT.jar
```

### 4. Vérifier le Démarrage

```bash
# Vérifier les processus Java
tasklist | Select-String "java"

# Vérifier les ports
netstat -ano | findstr "9091 9092 8082"

# Tester les services
curl http://localhost:9091/api/tasks
curl http://localhost:9092/api/reminders
curl http://localhost:8082/actuator/health
```

---

## 🔌 API Reference

### Task Service API

#### 1. GET /api/tasks
**Lister toutes les tâches**

```http
GET /api/tasks HTTP/1.1
Host: localhost:9091

Response: 200 OK
[
  {
    "id": 1,
    "title": "Terminer le projet",
    "description": "Finaliser l'implémentation",
    "completed": false,
    "createdAt": "2026-01-02T22:00:00",
    "updatedAt": "2026-01-02T22:00:00"
  }
]
```

#### 2. POST /api/tasks
**Créer une nouvelle tâche**

```http
POST /api/tasks HTTP/1.1
Host: localhost:9091
Content-Type: application/json

{
  "title": "Ma tâche",
  "description": "Description détaillée"
}

Response: 201 Created
{
  "id": 2,
  "title": "Ma tâche",
  "description": "Description détaillée",
  "completed": false,
  "createdAt": "2026-01-02T22:30:00",
  "updatedAt": "2026-01-02T22:30:00"
}
```

#### 3. GET /api/tasks/{id}
**Récupérer une tâche**

```http
GET /api/tasks/1 HTTP/1.1
Host: localhost:9091

Response: 200 OK
{
  "id": 1,
  "title": "Terminer le projet",
  ...
}
```

#### 4. PUT /api/tasks/{id}
**Modifier une tâche**

```http
PUT /api/tasks/1 HTTP/1.1
Host: localhost:9091
Content-Type: application/json

{
  "title": "Titre modifié",
  "description": "Description modifiée"
}

Response: 200 OK
```

#### 5. PATCH /api/tasks/{id}/complete
**Marquer une tâche comme complétée**

```http
PATCH /api/tasks/1/complete HTTP/1.1
Host: localhost:9091

Response: 200 OK
```

#### 6. DELETE /api/tasks/{id}
**Supprimer une tâche**

```http
DELETE /api/tasks/1 HTTP/1.1
Host: localhost:9091

Response: 204 No Content
```

---

### Reminder Service API

#### 1. GET /api/reminders
**Lister tous les rappels**

```http
GET /api/reminders HTTP/1.1
Host: localhost:9092

Response: 200 OK
[
  {
    "id": 1,
    "taskId": 1,
    "description": "Rappel important",
    "reminderDate": "2026-01-03T10:00:00",
    "createdAt": "2026-01-02T22:00:00"
  }
]
```

#### 2. POST /api/reminders
**Créer un rappel**

```http
POST /api/reminders HTTP/1.1
Host: localhost:9092
Content-Type: application/json

{
  "taskId": 1,
  "message": "Rappel important",
  "reminderTime": "2026-01-03T10:00:00"
}

Response: 201 Created
{
  "id": 1,
  "taskId": 1,
  "description": "Rappel important",
  "reminderDate": "2026-01-03T10:00:00"
}
```

#### 3. GET /api/reminders/task/{taskId}
**Lister les rappels d'une tâche**

```http
GET /api/reminders/task/1 HTTP/1.1
Host: localhost:9092

Response: 200 OK
[...]
```

#### 4. GET /api/reminders/{id}
**Récupérer un rappel**

```http
GET /api/reminders/1 HTTP/1.1
Host: localhost:9092

Response: 200 OK
{...}
```

#### 5. PUT /api/reminders/{id}
**Modifier un rappel**

```http
PUT /api/reminders/1 HTTP/1.1
Host: localhost:9092
Content-Type: application/json

{
  "taskId": 1,
  "message": "Message modifié",
  "reminderTime": "2026-01-03T15:00:00"
}

Response: 200 OK
```

#### 6. DELETE /api/reminders/{id}
**Supprimer un rappel**

```http
DELETE /api/reminders/1 HTTP/1.1
Host: localhost:9092

Response: 204 No Content
```

---

### Agent IA API

#### 1. POST /api/agent/chat
**Discuter avec l'agent IA**

```http
POST /api/agent/chat HTTP/1.1
Host: localhost:8082
Content-Type: application/json

{
  "message": "Crée une tâche urgente",
  "conversationId": "conv-001",
  "userId": "user-1"
}

Response: 200 OK
{
  "conversationId": "conv-001",
  "userId": "user-1",
  "message": "Crée une tâche urgente",
  "response": "J'ai créé la tâche 'urgente'. Elle a été enregistrée.",
  "toolsUsed": [
    {
      "name": "create_task",
      "status": "success",
      "result": {
        "id": 3,
        "title": "urgente",
        "completed": false
      }
    }
  ],
  "timestamp": "2026-01-02T22:30:00"
}
```

#### 2. GET /api/agent/chat/{conversationId}
**Récupérer l'historique de conversation**

```http
GET /api/agent/chat/conv-001 HTTP/1.1
Host: localhost:8082

Response: 200 OK
{
  "conversationId": "conv-001",
  "userId": "user-1",
  "messages": [
    {
      "role": "user",
      "content": "Crée une tâche urgente",
      "timestamp": "..."
    },
    {
      "role": "assistant",
      "content": "J'ai créé la tâche...",
      "timestamp": "..."
    }
  ]
}
```

---

## 💾 Base de Données

### Schéma Task

```sql
CREATE TABLE tasks (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(255) NOT NULL,
  description LONGTEXT,
  completed BOOLEAN DEFAULT FALSE,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE INDEX idx_tasks_completed ON tasks(completed);
CREATE INDEX idx_tasks_created_at ON tasks(created_at);
```

### Schéma Reminder

```sql
CREATE TABLE reminders (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  task_id BIGINT NOT NULL,
  description LONGTEXT,
  reminder_date DATETIME NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (task_id) REFERENCES tasks(id) ON DELETE CASCADE,
  INDEX idx_reminders_task_id (task_id),
  INDEX idx_reminders_date (reminder_date)
);
```

### Schéma Chat Messages

```sql
CREATE TABLE chat_messages (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  conversation_id VARCHAR(255) NOT NULL,
  user_id VARCHAR(255) NOT NULL,
  message VARCHAR(4000),
  response LONGTEXT,
  tools_used JSON,
  timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_chat_conv_id (conversation_id),
  INDEX idx_chat_user_id (user_id),
  INDEX idx_chat_timestamp (timestamp)
);
```

---

## 🧪 Tests

### Test unitaire - Task Service

```bash
cd task-service
mvnw.cmd test
```

### Test d'intégration - PowerShell

```powershell
# Vérifier les services
Write-Host "=== État des services ===" -ForegroundColor Green
tasklist | Select-String "java"

# Test 1: Créer une tâche
$taskBody = @{title="Test Tâche"; description="Pour tester"} | ConvertTo-Json
$taskResp = Invoke-WebRequest -Uri "http://localhost:9091/api/tasks" `
  -Method Post -ContentType "application/json" -Body $taskBody -UseBasicParsing
"✅ Task créée: " + ($taskResp.Content | ConvertFrom-Json).id

# Test 2: Créer un rappel
$reminderBody = @{
  taskId=($taskResp.Content | ConvertFrom-Json).id
  message="Rappel de test"
  reminderTime="2026-01-03T10:00:00"
} | ConvertTo-Json
$remResp = Invoke-WebRequest -Uri "http://localhost:9092/api/reminders" `
  -Method Post -ContentType "application/json" -Body $reminderBody -UseBasicParsing
"✅ Reminder créé: " + ($remResp.Content | ConvertFrom-Json).id

# Test 3: Chat avec Agent
$agentBody = @{
  message="Liste mes tâches"
  conversationId="test-001"
  userId="user-1"
} | ConvertTo-Json
$agentResp = Invoke-WebRequest -Uri "http://localhost:8082/api/agent/chat" `
  -Method Post -ContentType "application/json" -Body $agentBody -UseBasicParsing -ErrorAction SilentlyContinue
if ($agentResp) {
  "✅ Agent réponse: " + ($agentResp.Content | ConvertFrom-Json).response
}
```

### Test avec Postman

Voir la collection Postman fournie: `Task-Manager-API.postman_collection.json`

---

## ⚙️ Configuration

### application.properties - Task Service

```properties
spring.application.name=task-service
server.port=9091
spring.profiles.active=resilience

# Database
spring.datasource.url=jdbc:mysql://localhost:3306/task_db
spring.datasource.username=root
spring.datasource.password=
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect

# Eureka
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/
eureka.instance.preferIpAddress=true
eureka.instance.leaseRenewalIntervalInSeconds=10

# MCP Server
spring.ai.mcp.server.enabled=true
spring.ai.mcp.server.transport=webmvc
```

### application.properties - Reminder Service

```properties
spring.application.name=reminder-service
server.port=9092
spring.profiles.active=resilience

# Database
spring.datasource.url=jdbc:mysql://localhost:3306/reminder_db
spring.datasource.username=root
spring.datasource.password=
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.jpa.hibernate.ddl-auto=update

# Eureka
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/

# OpenFeign
feign.client.config.default.connectTimeout=5000
feign.client.config.default.readTimeout=5000

# MCP Server
spring.ai.mcp.server.enabled=true
```

### application.properties - Agent IA Service

```properties
spring.application.name=agent-ia-service
server.port=8082
spring.profiles.active=resilience

# Database
spring.datasource.url=jdbc:mysql://localhost:3306/agent_ia_db
spring.datasource.username=root
spring.datasource.password=
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# Eureka
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/

# Spring AI - Ollama
spring.ai.ollama.base-url=http://localhost:11434
spring.ai.ollama.model=llama2
spring.ai.ollama.embedding.model=nomic-embed-text

# OpenFeign
feign.client.config.default.connectTimeout=10000
feign.client.config.default.readTimeout=10000

# MCP Client
spring.ai.mcp.client.enabled=true
```

---

## 🔍 Troubleshooting

### Problème: Port déjà utilisé

```bash
# Trouver le processus occupant le port
netstat -ano | findstr ":9091"

# Arrêter le processus (remplacer PID)
taskkill /PID 12345 /F

# Ou arrêter tous les Java
Get-Process -Name java | Stop-Process -Force
```

### Problème: Erreur de connexion à la base de données

```bash
# Vérifier que MySQL est en cours d'exécution
mysql -u root -p

# Créer les bases de données
CREATE DATABASE task_db;
CREATE DATABASE reminder_db;
CREATE DATABASE agent_ia_db;
```

### Problème: Ollama ne répond pas

```bash
# Démarrer Ollama
ollama serve

# Télécharger le modèle llama2
ollama pull llama2

# Tester la connexion
curl http://localhost:11434/api/tags
```

### Problème: Service n'enregistre pas avec Eureka

```bash
# Vérifier que Eureka est en cours d'exécution
curl http://localhost:8761/eureka/apps

# Vérifier les logs du service
# Chercher: "Registering application... with eureka with status UP"
```

### Problème: Timeout sur les appels inter-service

**Solution**: Augmenter les timeouts dans les applications.properties

```properties
feign.client.config.default.connectTimeout=10000
feign.client.config.default.readTimeout=10000
resilience4j.circuitbreaker.instances.default.slowCallDurationThreshold=5000
```

---

## 📊 Métriques & Monitoring

### Health Check

```bash
curl http://localhost:9091/actuator/health
curl http://localhost:9092/actuator/health
curl http://localhost:8082/actuator/health
```

### Logs

```bash
# Voir les logs d'un service en temps réel
tail -f task-service/logs/application.log
```

### Circuit Breaker Status

```bash
curl http://localhost:8082/actuator/circuitbreakers
```

---

## 📝 Checkliste de Déploiement

- [ ] Java 17 installé
- [ ] MySQL créé et configuré
- [ ] Ollama en cours d'exécution
- [ ] Tous les services compilés (`mvnw clean package`)
- [ ] Eureka enregistré et démarré
- [ ] Task Service démarré (port 9091)
- [ ] Reminder Service démarré (port 9092)
- [ ] Agent IA Service démarré (port 8082)
- [ ] Tous les ports vérifiés avec `netstat`
- [ ] Tests Postman réussis
- [ ] Conversation avec Agent fonctionnelle

---

## 📞 Support & Contact

Pour toute question ou problème:
1. Consulter les logs: `logs/application.log`
2. Vérifier la configuration: `application.properties`
3. Tester avec Postman
4. Vérifier la connectivité réseau

---

**Dernière mise à jour**: 2 janvier 2026  
**Version**: 1.0  
**Statut**: ✅ Complet et Opérationnel
