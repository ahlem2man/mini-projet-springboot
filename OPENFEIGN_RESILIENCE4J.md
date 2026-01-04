# OpenFeign + Resilience4j Implementation

## ✅ Éléments Implémentés

### Task Service (port 9091)
- ✅ **ReminderClient** - Interface Feign pour appeler Reminder Service
- ✅ **ReminderClientFallback** - Fallback quand Reminder Service est down
- ✅ **TaskIntegrationService** - Service avec @CircuitBreaker pour la résilience
- ✅ Circuit Breaker: 50% failure threshold, 10s wait time
- ✅ Retry: 2 tentatives max
- ✅ Timeout: 3s par appel

### Reminder Service (port 9092)
- ✅ **TaskClient** - Déjà existant, interface Feign pour Task Service
- ✅ **TaskClientFallback** - Fallback intégré
- ✅ **ReminderIntegrationService** - Service avec @CircuitBreaker
- ✅ Même config Resilience4j que Task Service

---

## 📋 Configuration Détaillée

### Circuit Breaker Behavior

```
CLOSED (Normal)
  ↓ (50% failures detected)
OPEN (Calls rejected, fallback)
  ↓ (10s wait)
HALF_OPEN (Test one call)
  ↓ (Success/Failure)
CLOSED or OPEN
```

**Parametres:**
- `sliding-window-size: 10` - Observe les 10 derniers appels
- `failure-rate-threshold: 50%` - Ouvre si 50%+ d'erreurs
- `wait-duration-in-open-state: 10s` - Attend 10s avant retry
- `permitted-number-of-calls-in-half-open-state: 5` - Teste 5 appels en HALF_OPEN

### Retry Policy
- `max-attempts: 2` - Max 2 tentatives
- `wait-duration: 1s` - Attend 1s entre retry

### Timeout
- `timeout-duration: 3s` - Max 3s par appel
- `cancel-running-future: true` - Annule la tâche si timeout

---

## 🔗 Flux d'Appels Inter-Services

### Scénario 1: Créer Tâche + Rappel (Normal)
```
Agent IA
  ↓ MCP
Task Service (create_task)
  ↓ OpenFeign (TaskIntegrationService)
Reminder Service (create_reminder)
  ↓ Response
```

### Scénario 2: Reminder Service DOWN
```
Task Service appel TaskIntegrationService
  ↓ Circuit Breaker OPEN (après 50% failures)
  ↓ Fallback exécuté
Retour: "[CIRCUIT-BREAKER] Impossible de contacter..."
```

### Scénario 3: Partial Failure (Intermittent)
```
1er appel: FAILED
2e appel (Retry): SUCCESS
Résultat: OK (grâce au retry)
```

---

## 📂 Fichiers Créés

### Task Service

```
task-service/
├── src/main/java/com/example/taskservice/
│   ├── clients/
│   │   ├── ReminderClient.java              ← Feign interface
│   │   └── ReminderClientFallback.java      ← Fallback
│   └── service/
│       └── TaskIntegrationService.java      ← Appel avec CB
├── src/main/resources/
│   ├── application.properties                 ← Eureka + Feign config
│   └── application-resilience.properties     ← Circuit Breaker config
└── pom.xml                                    ← spring-cloud-starter-circuitbreaker-resilience4j
```

### Reminder Service

```
reminder-service/
├── src/main/java/com/example/reminderservice/
│   └── services/
│       └── ReminderIntegrationService.java  ← Appel avec CB
├── src/main/resources/
│   ├── application.properties                 ← Eureka + Feign config
│   └── application-resilience.properties     ← Circuit Breaker config
└── pom.xml                                    ← déjà configuré
```

---

## 🚀 Utilisation

### Task Service → Appeler Reminder Service

```java
@Service
public class TaskService {
    
    @Autowired
    private TaskIntegrationService integrationService;
    
    public void createTaskWithReminder(String title, String reminderText) {
        // 1. Créer la tâche
        Task task = new Task();
        task.setTitle(title);
        taskRepository.save(task);
        
        // 2. Créer un rappel via Reminder Service (avec CB)
        String result = integrationService.createReminderForTask(
            task.getId(), 
            reminderText
        );
        
        System.out.println("Reminder result: " + result);
    }
}
```

### Reminder Service → Vérifier Task

```java
@Service
public class ReminderService {
    
    @Autowired
    private ReminderIntegrationService integrationService;
    
    public void createReminder(Long taskId, String text) {
        // Vérifier que la tâche existe (appel inter-service avec CB)
        Boolean exists = integrationService.taskExists(taskId);
        
        if (exists) {
            Reminder reminder = new Reminder();
            reminder.setTaskId(taskId);
            reminder.setText(text);
            reminderRepository.save(reminder);
        } else {
            throw new RuntimeException("Task does not exist: " + taskId);
        }
    }
}
```

---

## 🧪 Tests de Résilience

### Test 1: Vérifier le Circuit Breaker

```bash
# Terminal 1: Arrêter Reminder Service
# Service va répondre aux erreurs pendant 10s

# Terminal 2: Vérifier les logs
curl http://localhost:9091/api/tasks/1/create-with-reminder
# Logs montreront: "[CIRCUIT-BREAKER] Impossible de contacter..."

# Attendre 10s, redémarrer Reminder Service
# Les appels vont remettre le CB à CLOSED
```

### Test 2: Vérifier le Retry

```bash
# Configurer un proxy pour simuler des erreurs intermittentes
# Faire 3 appels = 1er échoue, 2e réussit (retry) = OK
```

### Test 3: Vérifier le Timeout

```bash
# Ajouter un délai dans Reminder Service
# Les appels > 3s seront annulés et tomberont en timeout
# Circuit Breaker considérera ça comme une failure
```

---

## 📊 Métriques & Monitoring

### Vérifier l'état du Circuit Breaker

**Via Actuator (optionnel)**:
```bash
curl http://localhost:9091/actuator/circuitbreakersresilience4j/reminderService
```

**Via les logs**:
```
INFO  ... reminderService circuit breaker state: CLOSED
WARN  ... reminderService circuit breaker state: OPEN
INFO  ... reminderService circuit breaker state: HALF_OPEN
```

---

## ⚙️ Configuration Personnalisable

| Propriété | Valeur | Description |
|-----------|--------|-------------|
| `failure-rate-threshold` | 50 | % d'erreurs pour ouvrir le CB |
| `wait-duration-in-open-state` | 10000 | ms avant passer à HALF_OPEN |
| `sliding-window-size` | 10 | Nombre d'appels à observer |
| `max-attempts` (retry) | 2 | Nombre max de tentatives |
| `timeout-duration` | 3000 | ms avant timeout |

### Pour augmenter la résilience:
- ↓ `failure-rate-threshold` à 30% (plus strict)
- ↑ `max-attempts` à 3 (plus de retry)
- ↓ `wait-duration-in-open-state` à 5s (revenir faster)

### Pour plus de permissivité:
- ↑ `failure-rate-threshold` à 70% (moins strict)
- ↓ `max-attempts` à 1 (moins de retry)
- ↑ `wait-duration-in-open-state` à 20s (plus d'attente)

---

## 🔒 Bonnes Pratiques

✅ **Toujours avoir un fallback** - Message clair, pas null  
✅ **Configurer des timeouts** - Éviter les appels qui traînent  
✅ **Monitorer les CB** - Vérifier les états via logs  
✅ **Tester la dégradation** - Arrêter les services et vérifier  
✅ **Logging détaillé** - Tracer tous les appels inter-services  

---

## 📝 Architecture Finale

```
┌─────────────┐
│  Agent IA   │ (port 8082)
│  MCP Client │
└──────┬──────┘
       │ MCP
       ├─────────────────┬─────────────────┐
       │                 │                 │
    ┌──▼─────┐        ┌──▼────────┐       │
    │  Task  │        │ Reminder  │       │
    │Service │        │ Service   │       │
    │(9091)  │        │  (9092)   │       │
    └────┬───┘        └────┬──────┘       │
         │ Feign+CB         │ Feign+CB     │
         │                  │              │
         └──────────────────┘              │
              ↓                             │
         (OpenFeign)                    (MCP)
            (Resilience4j)                │
                                          │
                                    Other services
```

---

## ✅ Status

**OpenFeign:** ✅ CONFIGURÉ  
**Resilience4j:** ✅ CONFIGURÉ  
**Circuit Breaker:** ✅ CONFIGURÉ  
**Fallback:** ✅ CONFIGURÉ  
**Retry:** ✅ CONFIGURÉ  
**Timeout:** ✅ CONFIGURÉ  

**Prêt pour:** ✅ TESTS DE RÉSILIENCE
