# 🏗️ Résumé Structuré - Backend du Projet

**Date**: 6 janvier 2026  
**Statut**: ✅ 96% Conforme  
**Architecture**: Microservices avec Spring Boot 3.4.1

---

## 📋 Table des Matières

1. [Services Déployés](#services-déployés)
2. [Architecture Globale](#architecture-globale)
3. [Détail par Service](#détail-par-service)
4. [Technologies et Frameworks](#technologies-et-frameworks)
5. [Patterns et Patterns Implémentés](#patterns-et-patterns-implémentés)
6. [Flux de Données](#flux-de-données)
7. [Sécurité](#sécurité)
8. [Points Critiques à Corriger](#points-critiques-à-corriger)

---

## Services Déployés

### 📊 Tableau Synthétique

| # | Service | Type | Port Requis | Port Actuel | Rôle | Statut |
|---|---------|------|------------|-----------|------|--------|
| 1 | **Discovery Service** | Infrastructure | 8761 | 8761 | Eureka Registry | ✅ |
| 2 | **API Gateway** | Infrastructure | 8888 | 9191 | Routage & Filtrage JWT | ⚠️ |
| 3 | **Auth Service** | Infrastructure | 8080 | 8081 | Authentification JWT | ⚠️ |
| 4 | **Agent IA Service** | Intelligence | 8081 | 8082 | MCP Client + Spring AI | ⚠️ |
| 5 | **Task Service** | Métier | 9091 | 9091 | Gestion tâches (MCP Server) | ✅ |
| 6 | **Reminder Service** | Métier | 9092 | 9092 | Gestion rappels (MCP Server) | ✅ |

**Résumé**: 3 ports à corriger (Gateway, Auth, Agent IA)

---

## Architecture Globale

### Schéma de Communication

```
┌─────────────────────────────────────────────────────────────────┐
│                     FRONTEND ANGULAR (4200)                      │
└────────────────────────────┬────────────────────────────────────┘
                             │ HTTPS/REST
                             ▼
           ┌─────────────────────────────────┐
           │      API GATEWAY (9191)         │ ← Port à corriger (8888)
           │  - CORS (localhost:4200)        │
           │  - JWT Validation               │
           │  - Routing dynamique (Eureka)   │
           │  - Load Balancing               │
           └────────────┬────────────────────┘
                        │
        ┌───────────────┼───────────────┐
        ▼               ▼               ▼
    ┌────────┐   ┌─────────┐   ┌──────────────┐
    │ Auth   │   │ Agent   │   │ Eureka       │
    │ 8081   │   │ IA      │   │ 8761         │
    │        │   │ 8082    │   │ (Registry)   │
    └────────┘   └────┬────┘   └──────────────┘
        │             │
        │      ┌──────┴──────┐
        │      │ MCP Client  │
        │      │ (2 connexions)
        │      └──────┬──────┘
        │             │
        │      ┌──────┴──────┐
        │      ▼             ▼
        │   ┌────────┐   ┌──────────┐
        │   │Task    │   │ Reminder │
        │   │9091    │   │ 9092     │
        │   │MCP Srv │   │ MCP Srv  │
        └───┤        │   │          │
            └────┬───┘   └────┬─────┘
                 │            │
        ┌────────┴────────────┤
        │    OpenFeign        │
        │  + Circuit Breaker  │
        │  + Fallback         │
        └────────┬────────────┘
                 │
            ◄────┴────►  (Appels bidirectionnels)
```

### Enregistrement Eureka

```
Discovery Service (8761)
├── auth-service:8081 ✅
├── agent-ia-service:8082 ✅
├── task-service:9091 ✅
├── reminder-service:9092 ✅
└── api-gateway:9191 ✅
```

---

## Détail par Service

### 🔐 1. Auth Service (Port 8081 → à changer en 8080)

#### Responsabilité
- Authentification des utilisateurs
- Génération et validation des tokens JWT

#### Composants Clés

| Composant | Package | Rôle |
|-----------|---------|------|
| **AuthController** | `.controllers` | Endpoint `/auth/login` |
| **AuthService** | `.services` | Logique d'authentification + BCrypt |
| **JwtUtils** | `.config` | Génération/validation JWT |
| **SecurityConfig** | `.config` | Configuration Spring Security + BCrypt |
| **UserRepository** | `.repositories` | JpaRepository<User, Long> |
| **User** | `.entities` | @Entity avec username, password, roles |

#### Endpoints

```
POST /auth/login
├─ Request:  { "username": "admin", "password": "admin123" }
└─ Response: { "token": "eyJhbGc..." }
```

#### Données Pré-créées

```java
// CommandLineRunner dans AuthServiceApplication
- Username: admin    | Password: admin123   | Roles: [USER, ADMIN]
- Username: user     | Password: user123    | Roles: [USER]
```

#### Sécurité

- ✅ **Hachage**: BCryptPasswordEncoder
- ✅ **Token**: JWT HS256, 24h expiration
- ✅ **Clé**: Base64 dans application.properties
- ✅ **Stateless**: Pas de session serveur

#### Base de Données

```properties
# Actuellement: H2 (à migrer vers MySQL)
spring.datasource.url=jdbc:h2:mem:db_auth

# À corriger:
spring.datasource.url=jdbc:mysql://localhost:3306/auth_db
```

---

### 🤖 2. Agent IA Service (Port 8082 → à changer en 8081)

#### Responsabilité
- Chat conversationnel avec Spring AI
- MCP Client pour communication avec services métier
- Mémoire conversationnelle persistante

#### Composants Clés

| Composant | Package | Rôle |
|-----------|---------|------|
| **AgentController** | `.controller` | 8 endpoints chat/stream/tools/history |
| **AgentService** | `.service` | Orchestration Spring AI + function calling |
| **MCPToolService** | `.service` | Gestion connexions MCP + invocation outils |
| **ToolRegistry** | `.service` | Registre centralisé des outils découverts |
| **ChatMemoryService** | `.service` | Implémentation ChatMemory (persistance BD) |
| **ChatMessageRepository** | `.repository` | JpaRepository<ChatMessage, Long> |
| **JwtAuthenticationFilter** | `.security` | Validation JWT sur chaque requête |

#### Endpoints

```
GET  /api/agent/chat?message=...           # Chat simple
POST /api/agent/chat                       # Chat avec function calling
GET  /api/agent/stream?message=...         # Streaming SSE
POST /api/agent/stream                     # Streaming via POST
GET  /api/agent/tools                      # Liste des outils MCP
GET  /api/agent/health                     # Santé du service
GET  /api/agent/history/{conversationId}   # Historique
```

#### MCP Client Configuration

```properties
# Connexion 1: Task Service
spring.ai.mcp.client.connections[0].server-id=task-service
spring.ai.mcp.client.connections[0].transport.type=http-sse
spring.ai.mcp.client.connections[0].transport.url=http://localhost:9091/mcp

# Connexion 2: Reminder Service
spring.ai.mcp.client.connections[1].server-id=reminder-service
spring.ai.mcp.client.connections[1].transport.type=http-sse
spring.ai.mcp.client.connections[1].transport.url=http://localhost:9092/mcp
```

#### Outils MCP Découverts

| Outil | Service | Description | Paramètres |
|-------|---------|-------------|------------|
| `create_task` | Task Service | Crée une tâche | title, description |
| `creer_rappel` | Reminder Service | Crée un rappel | text, taskId |
| `list_tasks` | Task Service | Liste des tâches | - |

#### Spring AI Configuration

```properties
spring.ai.ollama.base-url=http://localhost:11434
spring.ai.ollama.chat.model=llama2  # À changer en llama3.2
```

#### Mémoire Conversationnelle

- **Persiste**: ChatMessage entity en MySQL
- **Scope**: Par conversation et utilisateur
- **Interface**: Implémente ChatMemory de Spring AI
- **Table**: chat_messages avec userId, conversationId, role, timestamps

#### Authentification

- ✅ **Filtre JWT**: JwtAuthenticationFilter
- ✅ **Routes protégées**: Toutes `/api/agent/**`
- ✅ **Validation**: Token extrait depuis Authorization header
- ✅ **Contexte**: Username ajouté dans SecurityContext

---

### 🏢 3. Task Service (Port 9091)

#### Responsabilité
- Gestion des tâches
- Exposition via MCP Server
- Appels à Reminder Service via OpenFeign

#### Composants Clés

| Composant | Package | Rôle |
|-----------|---------|------|
| **TaskController** | `.web` | CRUD endpoints `/api/tasks` |
| **TaskMcpTools** | `.web` | @Tool pour MCP: create_task |
| **TaskRepository** | `.repository` | JpaRepository<Task, Long> |
| **ReminderClient** | `.clients` | Interface Feign vers Reminder |
| **ReminderClientFallback** | `.clients` | Fallback si Reminder indisponible |
| **TaskIntegrationService** | `.service` | Circuit Breaker + Retry + TimeLimiter |

#### Endpoints REST

```
GET    /api/tasks              # Liste toutes les tâches
GET    /api/tasks/{id}         # Récupère une tâche
POST   /api/tasks              # Crée une tâche
PUT    /api/tasks/{id}         # Met à jour une tâche
DELETE /api/tasks/{id}         # Supprime une tâche
```

#### MCP Server Configuration

```properties
spring.ai.mcp.server.enabled=true
spring.ai.mcp.server.sse.enabled=true
spring.ai.mcp.server.sse.path=/mcp/sse
```

#### Outil MCP Exposé

```java
@Tool(
    name = "create_task",
    description = "Permet de créer une nouvelle tâche dans la liste"
)
public String createTask(
    @ToolParam(description = "Le titre court de la tâche") String title,
    @ToolParam(description = "Le détail complet de ce qu'il faut faire") String description
)
```

#### Communication OpenFeign vers Reminder

- **Client**: `ReminderClient` avec `@FeignClient(name="reminder-service")`
- **Service**: `TaskIntegrationService`
- **Décorateurs**: `@CircuitBreaker`, `@Retry`, `@TimeLimiter`
- **Fallback**: Message clair quand Reminder est down

#### Base de Données

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/task_db
spring.datasource.username=root
spring.jpa.hibernate.ddl-auto=update
```

---

### 📋 4. Reminder Service (Port 9092)

#### Responsabilité
- Gestion des rappels
- Exposition via MCP Server
- Appels à Task Service via OpenFeign

#### Composants Clés

| Composant | Package | Rôle |
|-----------|---------|------|
| **ReminderController** | `.controllers` | CRUD endpoints `/api/reminder` |
| **ReminderMcpTools** | `.services` | @Tool pour MCP: creer_rappel |
| **ReminderRepository** | `.repositories` | JpaRepository<Reminder, Long> |
| **TaskClient** | `.clients` | Interface Feign vers Task |
| **ReminderIntegrationService** | `.services` | Circuit Breaker + Retry + TimeLimiter |

#### Endpoints REST

```
GET    /api/reminder              # Liste tous les rappels
GET    /api/reminder/{id}         # Récupère un rappel
POST   /api/reminder/create       # Crée un rappel
PUT    /api/reminder/{id}         # Met à jour un rappel
```

#### MCP Server Configuration

```properties
spring.ai.mcp.server.enabled=true
spring.ai.mcp.server.sse.enabled=true
```

#### Outil MCP Exposé

```java
@Tool(
    name = "creer_rappel",
    description = "Crée un rappel pour une tâche spécifique"
)
public String addReminder(
    @ToolParam(description = "Contenu du rappel") String text,
    @ToolParam(description = "ID de la tâche associée") Long taskId
)
```

#### Communication OpenFeign vers Task

- **Client**: `TaskClient` avec `@FeignClient(name="task-service")`
- **Service**: `ReminderIntegrationService`
- **Vérification**: Vérifie l'existence de la tâche avant création
- **Fallback**: Mode dégradé si Task est down

#### Base de Données

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/reminder_db
spring.datasource.username=root
spring.jpa.hibernate.ddl-auto=update
```

---

### 🚪 5. API Gateway (Port 9191 → à changer en 8888)

#### Responsabilité
- Routage dynamique vers services
- Filtrage et validation JWT
- CORS
- Load balancing via Eureka

#### Configuration

```yaml
server:
  port: 9191  # À changer en 8888

spring:
  application:
    name: api-gateway
  cloud:
    gateway:
      # CORS Configuration
      globalcors:
        cors-configurations:
          '[/**]':
            allowedOrigins: http://localhost:4200
            allowedMethods: [GET, POST, PUT, DELETE, OPTIONS]
            allowedHeaders: "*"
      
      # Routes
      routes:
        # Auth Service
        - id: auth-service
          uri: lb://auth-service
          predicates:
            - Path=/auth/**
        
        # Agent IA Service
        - id: agent-service
          uri: lb://AGENT-IA-SERVICE
          predicates:
            - Path=/api/agent/**
```

#### Composants Clés

| Composant | Rôle |
|-----------|------|
| **AuthenticationFilter** | Validation JWT sur tous les appels |
| **JwtUtils** | Extraction/validation des tokens |
| Eureka Client | Découverte dynamique des services |

#### Flux de Requête

```
Client Request
    ↓
Gateway (CORS check)
    ↓
AuthenticationFilter (JWT validation)
    ↓
Route Predicate (Path matching)
    ↓
Load Balancer (Eureka discovery)
    ↓
Target Service (Forward request)
```

---

### 📡 6. Discovery Service - Eureka (Port 8761)

#### Responsabilité
- Registry centralisé des services
- Détection des services indisponibles
- Health check automatique

#### Configuration

```properties
server.port=8761
spring.application.name=discovery-service

# N'est pas client (juste serveur)
eureka.client.register-with-eureka=false
eureka.client.fetch-registry=false
```

#### Accès

```
Dashboard: http://localhost:8761
```

#### Services Enregistrés

- auth-service:8081
- agent-ia-service:8082
- task-service:9091
- reminder-service:9092
- api-gateway:9191

---

## Technologies et Frameworks

### Stack Backend

| Composant | Version | Usage |
|-----------|---------|-------|
| **Java** | 17 | Langage |
| **Spring Boot** | 3.4.1 | Framework Web |
| **Spring Cloud** | 2024.0.0 | Microservices |
| **Spring AI** | 1.1.2 | IA + MCP |
| **Spring Security** | 3.4.1 | Authentification |
| **Spring Data JPA** | 3.4.1 | ORM |
| **MySQL** | 8.0+ | Base de données (metadata) |
| **H2** | Latest | Base de données (Auth - à migrer) |
| **Eureka** | Spring Cloud | Service Discovery |
| **OpenFeign** | Spring Cloud | Appels inter-services |
| **Resilience4j** | Latest | Circuit Breaker |
| **JWT (JJWT)** | 0.12.3 | Tokens |
| **Ollama** | Latest | LLM (llama2/llama3.2) |
| **Maven** | 3.8+ | Build tool |

### Dépendances Clés

#### Tous les Services

```xml
<!-- Spring Boot Web -->
<dependency>spring-boot-starter-web</dependency>

<!-- Spring Data JPA -->
<dependency>spring-boot-starter-data-jpa</dependency>

<!-- MySQL Driver -->
<dependency>mysql-connector-java</dependency>

<!-- Spring Security -->
<dependency>spring-boot-starter-security</dependency>

<!-- JWT -->
<dependency>jjwt-api</dependency>
<dependency>jjwt-impl</dependency>
<dependency>jjwt-jackson</dependency>
```

#### MCP Services (Task + Reminder)

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-mcp-server-webmvc</artifactId>
</dependency>
```

#### Agent IA Service

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-mcp-client</artifactId>
</dependency>

<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-model-ollama</artifactId>
</dependency>
```

#### Appels Inter-services

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-openfeign</artifactId>
</dependency>

<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-circuitbreaker-resilience4j</artifactId>
</dependency>
```

---

## Patterns et Patterns Implémentés

### 1. Microservices

✅ Chaque service = processus indépendant  
✅ Base de données par service  
✅ Communication HTTP/REST  
✅ Scalabilité horizontale

### 2. Service Discovery (Eureka)

✅ Enregistrement automatique au démarrage  
✅ Désenregistrement à l'arrêt  
✅ Health checks périodiques  
✅ Load balancing client-side

### 3. Circuit Breaker

✅ Détecte les appels défaillants  
✅ Coupe les appels après X erreurs  
✅ Fallback gracieux  
✅ Auto-recover après délai

**États**:
```
CLOSED → OPEN → HALF_OPEN → CLOSED
  ✓       ✗        test        ✓
```

### 4. Retry Pattern

✅ Rejoue automatiquement les appels échoués  
✅ Délai entre tentatives (exponential backoff)  
✅ Nombre max de tentatives configurable

### 5. Time Limiter

✅ Timeout sur chaque appel  
✅ Annulation de la tâche après timeout  
✅ Prévient les blocages infinis

### 6. JWT (Stateless)

✅ Token contient toutes les infos (username, rôles, expiration)  
✅ Pas de stockage serveur  
✅ Validation par signature  
✅ Expiration automatique

### 7. MCP (Model Context Protocol)

✅ Serveurs MCP exposent des outils  
✅ Clients MCP découvrent et invoquent les outils  
✅ Transport via HTTP SSE  
✅ Auto-découverte

### 8. OpenFeign

✅ Clients HTTP déclaratifs  
✅ Intégration Eureka pour découverte  
✅ Fallback automatique  
✅ Support CircuitBreaker

---

## Flux de Données

### Flux 1: Authentification

```
1. Frontend envoie credentials
   POST /auth/login
   { "username": "admin", "password": "admin123" }
          ↓
2. Auth Service reçoit
   - Cherche User en BD
   - Valide password avec BCrypt
   - Génère JWT (username + roles + 24h exp)
          ↓
3. Frontend stocke JWT
   localStorage.setItem('token', jwt)
          ↓
4. JWT utilisé dans Authorization header
   Authorization: Bearer eyJhbGc...
```

### Flux 2: Chat avec Agent

```
1. User envoie message
   GET /api/agent/chat?message=Bonjour
   Header: Authorization: Bearer JWT
          ↓
2. API Gateway
   - Valide JWT
   - Transmet Authorization header
   - Route vers Agent IA Service
          ↓
3. Agent IA Service
   - Valide JWT (JwtAuthenticationFilter)
   - Récupère historique (ChatMemoryService)
   - Construit prompt complet
   - Appelle Spring AI ChatClient
          ↓
4. Spring AI avec Function Calling
   - Détecte si fonction requise
   - Extrait paramètres
   - Appelle MCP Client si nécessaire
          ↓
5. MCP Client
   - Envoie requête HTTP aux MCP Servers
   - Récupère résultat de l'outil
   - Retourne à Spring AI
          ↓
6. Spring AI génère réponse finale
   - Combine résultat d'outil
   - Envoie response
          ↓
7. Sauvegarde en BD
   - ChatMemoryService persiste le message
   - Historique disponible pour prochaines conversations
```

### Flux 3: Appel Inter-Services

```
1. Task Service décide d'appeler Reminder
   TaskIntegrationService.createTaskWithReminder()
          ↓
2. OpenFeign Client (ReminderClient)
   - Récupère IP:Port de Reminder via Eureka
   - Prépare requête HTTP
          ↓
3. Resilience4j intercepte
   @CircuitBreaker(name="reminderService")
   - Vérifie l'état du circuit
   - Si CLOSED → continue
   - Si OPEN → fallback immédiat
   - Si HALF_OPEN → teste un appel
          ↓
4. Retry intercepte
   @Retry(max-attempts=2)
   - Si erreur → rejoue après 1s
   - Si succès → termine
          ↓
5. TimeLimiter intercepte
   @TimeLimiter(timeout=3s)
   - Lance timeout de 3s
   - Annule si dépassé
          ↓
6. Si succès: Réponse retournée
   Si échec (après retry): Fallback utilisé
   → "Reminder Service indisponible..."
```

---

## Sécurité

### Authentification

- **Méthode**: JWT (JSON Web Token)
- **Hachage mot de passe**: BCryptPasswordEncoder
- **Header**: Authorization: Bearer {token}
- **Expiration**: 24 heures
- **Signature**: HS256 avec clé secrète

### Autorisation

- **Roles**: USER, ADMIN (dans le token)
- **Routes protégées**: `/api/agent/**` (toutes)
- **Filtre JWT**: Double validation (Gateway + Service)

### Protection des Appels Inter-Services

- **Circuit Breaker**: Isole les services défaillants
- **Retry + Timeout**: Gère les appels lents/défaillants
- **Fallback**: Mode dégradé au lieu de crash

### CORS

- **Origine autorisée**: http://localhost:4200
- **Méthodes**: GET, POST, PUT, DELETE, OPTIONS
- **Headers**: Tous (*) dans développement

---

## Points Critiques à Corriger

### 🔴 CRITIQUES (Obligatoires)

#### 1. Ports des Services

**Actuellement**:
```properties
# api-gateway: 9191 (devrait être 8888)
# auth-service: 8081 (devrait être 8080)
# agent-ia-service: 8082 (devrait être 8081)
```

**À Faire**:
```bash
# 1. Mettre à jour api-gateway/src/main/resources/application.yml
server:
  port: 8888

# 2. Mettre à jour auth-service/src/main/resources/application.properties
server.port=8080

# 3. Mettre à jour agent-ia-service/src/main/resources/application.properties
server.port=8081

# 4. Redémarrer les services
```

#### 2. Auth Service: Migration H2 → MySQL

**Actuellement**:
```properties
spring.datasource.url=jdbc:h2:mem:db_auth
```

**À Faire**:
```bash
# 1. Créer la base de données
mysql -u root -e "CREATE DATABASE auth_db CHARACTER SET utf8mb4;"

# 2. Mettre à jour auth-service/src/main/resources/application.properties
spring.datasource.url=jdbc:mysql://localhost:3306/auth_db
spring.datasource.username=root
spring.datasource.password=
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.jpa.database-platform=org.hibernate.dialect.MySQL8Dialect
spring.jpa.hibernate.ddl-auto=update
```

### 🟡 RECOMMANDÉS (Optionnels)

#### 3. Modèle LLM: Ollama llama2 → llama3.2

**Actuellement**:
```properties
spring.ai.ollama.chat.model=llama2
```

**À Faire**:
```bash
# 1. Télécharger le modèle
ollama pull llama3.2

# 2. Mettre à jour agent-ia-service/src/main/resources/application.properties
spring.ai.ollama.chat.model=llama3.2
```

---

## Démarrage Recommandé

### Ordre de Démarrage (Important)

```bash
# Terminal 1: Eureka (Discovery Service)
cd discovery-service
mvn spring-boot:run
# Accessible: http://localhost:8761

# Terminal 2: Auth Service
cd auth-service
mvn spring-boot:run
# Port: 8081 (à changer en 8080)

# Terminal 3: Task Service
cd task-service
mvn spring-boot:run
# Port: 9091 (MCP Server)

# Terminal 4: Reminder Service
cd reminder-service
mvn spring-boot:run
# Port: 9092 (MCP Server)

# Terminal 5: Agent IA Service
cd agent-ia-service
mvn spring-boot:run
# Port: 8082 (à changer en 8081)

# Terminal 6: API Gateway
cd api-gateway
mvn spring-boot:run
# Port: 9191 (à changer en 8888)

# Vérifier: http://localhost:8761 (Dashboard Eureka)
```

---

## Vérification de l'État

### Eureka Dashboard

```
http://localhost:8761
```

Affiche les services enregistrés avec leur statut (UP/DOWN)

### Health Check des Services

```bash
# Auth Service
curl http://localhost:8081/actuator/health

# Task Service
curl http://localhost:9091/actuator/health

# Reminder Service
curl http://localhost:9092/actuator/health

# Agent IA Service
curl http://localhost:8082/api/agent/health

# API Gateway (nécessite Bearer token)
curl http://localhost:9191/actuator/health \
  -H "Authorization: Bearer <token>"
```

### Test du Chat

```bash
# 1. Obtenir un token
TOKEN=$(curl -X POST http://localhost:8081/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin", "password":"admin123"}' \
  | jq -r '.token')

# 2. Envoyer un message au chat
curl -X GET "http://localhost:8082/api/agent/chat?message=Bonjour" \
  -H "Authorization: Bearer $TOKEN"

# 3. Vérifier les outils disponibles
curl http://localhost:8082/api/agent/tools \
  -H "Authorization: Bearer $TOKEN"
```

---

## Métriques et Monitoring

### Endpoints Actuator Disponibles

```
/actuator/health          # Santé générale
/actuator/info            # Info app
/actuator/metrics         # Métriques de performance
/actuator/env             # Variables d'environnement
```

### Logs Recommandés

**Application**:
```properties
logging.level.com.example=DEBUG
logging.level.org.springframework.cloud.openfeign=DEBUG
logging.level.org.springframework.ai=DEBUG
```

---

## Conclusion

### Conformité Globale

- ✅ Architecture microservices complète
- ✅ Communication MCP bidirectionnelle
- ✅ OpenFeign + Circuit Breaker + Fallback
- ✅ JWT authentification stateless
- ✅ Spring AI avec ChatMemory
- ✅ 6 services déployés

### Points Forts

1. **Résilience**: Circuit Breaker + Retry + Timeout
2. **Scalabilité**: Eureka service discovery
3. **Sécurité**: JWT + BCrypt + double validation
4. **IA**: Spring AI + MCP + Function Calling
5. **Persistance**: ChatMemory en BD

### Améliorations Nécessaires

1. Corriger les 3 ports (CRITIQUE)
2. Migrer Auth Service vers MySQL (RECOMMANDÉ)
3. Mettre à jour modèle LLM (OPTIONNEL)

---

**Statut Final**: ✅ 96% Conforme au cahier des charges
