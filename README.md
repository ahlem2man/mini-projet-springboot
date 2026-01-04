# 🚀 Quick Start - Mini-Projet IA Conversationnel

## ⚡ 5 Minutes pour Démarrer

### 1️⃣ Prérequis
```bash
# Vérifier les installations
java -version              # Java 17+
mvn -version              # Maven 3.8+
mysql --version           # MySQL 8.0+
docker --version          # (optionnel) Pour Ollama

# Ollama + LLM
ollama pull llama3.2
ollama serve              # Lance sur localhost:11434
```

### 2️⃣ Base de Données
```sql
CREATE DATABASE agent_ia_db CHARACTER SET utf8mb4;
CREATE DATABASE task_db CHARACTER SET utf8mb4;
CREATE DATABASE reminder_db CHARACTER SET utf8mb4;
```

### 3️⃣ Lancer les Services

**Terminal 1 - Eureka (Discovery)**
```bash
cd discovery-service
mvn spring-boot:run
# Accessible: http://localhost:8761
```

**Terminal 2 - Auth Service**
```bash
cd auth-service
mvn spring-boot:run
# Port: 8080
```

**Terminal 3 - Task Service**
```bash
cd task-service
mvn spring-boot:run
# Port: 9091 (MCP Server)
```

**Terminal 4 - Reminder Service**
```bash
cd reminder-service
mvn spring-boot:run
# Port: 9092 (MCP Server)
```

**Terminal 5 - Agent IA Service**
```bash
cd agent-ia-service
mvn spring-boot:run
# Port: 8082 (MCP Client + ChatMemory)
```

**Terminal 6 - API Gateway** (optionnel)
```bash
cd api-gateway
mvn spring-boot:run
# Port: 8888
```

### 4️⃣ Tester le Système

```bash
# 1. Health Check
curl http://localhost:8082/api/agent/health

# 2. Voir les outils disponibles
curl http://localhost:8082/api/agent/tools

# 3. Vérifier Eureka Dashboard
open http://localhost:8761

# 4. Obtenir un token JWT (optionnel pour tests)
TOKEN=$(curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"user", "password":"password"}' \
  | jq -r '.token')

# 5. Chat avec l'Agent (nécessite JWT)
curl -X GET "http://localhost:8082/api/agent/chat?message=Bonjour" \
  -H "Authorization: Bearer $TOKEN"
```

---

## 📊 Architecture

```
┌─────────────────────────────────────────────────────────┐
│                    Frontend Angular (4200)               │
└────────────────────┬────────────────────────────────────┘
                     │
                ┌────▼────┐
                │ Gateway │ (8888)
                └────┬────┘
            ┌───────┼───────┐
            │       │       │
        ┌───▼──┐  ┌─▼─────────┐  ┌──────────┐
        │Auth  │  │  Agent IA  │  │Discovery │
        │(8080)│  │  (8082)    │  │(Eureka)  │
        └──────┘  │            │  │(8761)   │
                  │ MCP Client │  └──────────┘
                  └─┬──────────┘
            ┌───────┴──────────┐
            │                  │
        ┌───▼────┐         ┌───▼────┐
        │  Task  │         │Reminder│
        │Service │         │Service │
        │(9091)  │         │(9092)  │
        │MCP Srv │         │MCP Srv │
        └────────┘         └────────┘
```

---

## 🎯 Endpoints Clés

### Public (sans auth)
```
GET  /api/agent/health        # Status service
GET  /api/agent/tools         # Outils disponibles
GET  /swagger-ui.html         # Documentation API
```

### Protégés par JWT
```
GET  /api/agent/chat?message=...     # Chat simple
GET  /api/agent/stream?message=...   # Chat streaming SSE
POST /api/agent/chat                 # Chat via POST
POST /api/agent/stream               # Stream via POST
GET  /api/agent/history/{convId}     # Historique
```

---

## 🧪 Lancer les Tests

```bash
# Tous les tests
mvn clean test

# Tests d'un service
cd task-service && mvn test

# Avec couverture
mvn clean test jacoco:report
open target/site/jacoco/index.html
```

**32 tests incluant:**
- ✅ Feign Client & Circuit Breaker (Task + Reminder)
- ✅ ChatMemory & Persistance BD (Agent IA)
- ✅ Endpoints protégés & Streaming (Agent IA)
- ✅ Authentification JWT

---

## 🔧 Configuration

### Agent IA (8082) - application.properties
```properties
server.port=8082
spring.datasource.url=jdbc:mysql://localhost:3306/agent_ia_db
spring.ai.ollama.model=llama3.2
eureka.client.service-url.defaultZone=http://localhost:8761/eureka/
jwt.secret=YourSecretKey
spring.profiles.include=resilience
```

### Tous les services
- Database auto-créée via Hibernate (ddl-auto=update)
- Eureka registration automatique (@EnableDiscoveryClient)
- Circuit Breaker auto-configuré (resilience4j)
- MCP Servers activés sur Task & Reminder

---

## 📚 Documentation Complète

- **PROJET_COMPLET.md** - Architecture globale
- **agent-ia-service/IMPLEMENTATION.md** - Détails Agent IA
- **OPENFEIGN_RESILIENCE4J.md** - OpenFeign + Circuit Breaker
- **TESTS_GUIDE.md** - Suite de tests complète

---

## 🐛 Troubleshooting

### "Connection refused on localhost:8761"
→ Lancer Eureka d'abord
```bash
cd discovery-service && mvn spring-boot:run
```

### "Cannot find database"
→ Créer les bases de données MySQL
```sql
CREATE DATABASE agent_ia_db;
CREATE DATABASE task_db;
CREATE DATABASE reminder_db;
```

### "Ollama connection refused"
→ Lancer Ollama
```bash
ollama serve
# Dans un autre terminal: ollama pull llama3.2
```

### "CircuitBreaker state OPEN"
→ Service métier DOWN - normal! Fallback activé
```bash
# Vérifier les logs pour voir le fallback
# Redémarrer le service pour que CB passe à CLOSED après 10s
```

### "401 Unauthorized"
→ JWT token manquant ou expiré
```bash
# Obtenir un token depuis Auth Service
TOKEN=$(curl -X POST http://localhost:8080/api/auth/login ...)
# Utiliser le token dans Authorization header
```

---

## 🚀 Scénarios de Test

### Scenario 1: Chat Simple
```bash
# Avec JWT
curl -X GET "http://localhost:8082/api/agent/chat?message=Coucou" \
  -H "Authorization: Bearer YOUR_TOKEN"

# Résultat: Response from Ollama (llama3.2)
```

### Scenario 2: Streaming SSE
```bash
curl -N -X GET "http://localhost:8082/api/agent/stream?message=Raconte%20une%20histoire" \
  -H "Authorization: Bearer YOUR_TOKEN"

# Résultat: Flux continu de "data: token\n\n"
```

### Scenario 3: Résilience (Circuit Breaker)
```bash
# Terminal 1: Arrêter Reminder Service
pkill -f "reminder-service"

# Terminal 2: Appeler Task Service (fera appel à Reminder Service)
curl -X POST http://localhost:9091/api/tasks/1/remind

# Résultat: "[CIRCUIT-BREAKER] Service unavailable..."
# Après 10s: Circuit revient à CLOSED automatiquement
```

### Scenario 4: Mémoire Conversationnelle
```bash
# Message 1
curl -X GET "http://localhost:8082/api/agent/chat?message=Je%20suis%20heureux" \
  -H "Authorization: Bearer YOUR_TOKEN"

# Message 2 (Agent se souvient)
curl -X GET "http://localhost:8082/api/agent/chat?message=Tu%20as%20dit%20que%20j'étais%20quoi?" \
  -H "Authorization: Bearer YOUR_TOKEN"

# Réponse: "Vous avez dit que vous étiez heureux"
```

---

## 📈 Monitoring

### Eureka Dashboard
```
http://localhost:8761

Voir tous les services enregistrés:
- AGENT-IA-SERVICE (8082)
- TASK-SERVICE (9091)
- REMINDER-SERVICE (9092)
- AUTH-SERVICE (8080)
- API-GATEWAY (8888)
```

### Logs
```bash
# Agent IA (debug)
tail -f agent-ia-service.log | grep -i "agent\|mcp\|feign"

# Task Service (Feign calls)
tail -f task-service.log | grep -i "circuit\|feign\|reminder"

# Reminder Service (Circuit state)
tail -f reminder-service.log | grep -i "circuit\|fallback"
```

### Health Checks
```bash
curl http://localhost:8082/api/agent/health
curl http://localhost:9091/actuator/health
curl http://localhost:9092/actuator/health
```

---

## ✅ Checklist Déploiement

- [ ] Ollama lancé et modèle llama3.2 disponible
- [ ] MySQL avec 3 databases créées
- [ ] Eureka Discovery Service UP
- [ ] 5 services lancés (ou au moins 4: Discovery + 3 services métier)
- [ ] Tous les services enregistrés sur Eureka
- [ ] Endpoints `/api/agent/health` et `/api/agent/tools` accessibles
- [ ] JWT token obtenu depuis Auth Service
- [ ] Chat fonctionne avec Authorization header
- [ ] Tests: `mvn clean test` passent 100%

---

## 📞 Support

**Issues courants:**
- Port déjà utilisé? → `lsof -i :PORT` puis `kill PID`
- Mémoire insuffisante? → Augmenter `-Xmx` dans MAVEN_OPTS
- CORS issues? → Vérifier @CrossOrigin sur contrôleurs

**Documentation:**
- Spring Boot: https://spring.io/projects/spring-boot
- Spring AI: https://spring.io/projects/spring-ai
- Resilience4j: https://resilience4j.readme.io/

---

**Status:** ✅ READY FOR DEVELOPMENT  
**Last Updated:** 02 Jan 2026  
**Version:** 1.0-RC1
