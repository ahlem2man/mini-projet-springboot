# Script de test pour Function Calling
# Teste les 3 outils disponibles: create_task, create_reminder, list_tasks

$baseUrl = "http://localhost:8082/api/agent"

Write-Host "======================================" -ForegroundColor Cyan
Write-Host "  TEST FUNCTION CALLING - AGENT IA" -ForegroundColor Cyan
Write-Host "======================================" -ForegroundColor Cyan

# Test 1: Health Check (sans authentification)
Write-Host "`n[1] Health Check..." -ForegroundColor Yellow
try {
    $health = Invoke-WebRequest -Uri "$baseUrl/health" -Method Get -UseBasicParsing
    Write-Host "✅ Service actif (HTTP $($health.StatusCode))" -ForegroundColor Green
} catch {
    Write-Host "❌ Service indisponible: $($_.Exception.Message)" -ForegroundColor Red
    exit 1
}

# Test 2: Liste les outils disponibles (sans authentification)
Write-Host "`n[2] Tools disponibles..." -ForegroundColor Yellow
try {
    $toolsResp = Invoke-WebRequest -Uri "$baseUrl/tools" -Method Get -UseBasicParsing
    Write-Host "✅ Réponse reçue (HTTP $($toolsResp.StatusCode))" -ForegroundColor Green
    Write-Host "   Contenu brut: $($toolsResp.Content.Substring(0, [Math]::Min(200, $toolsResp.Content.Length)))" -ForegroundColor Gray
} catch {
    Write-Host "❌ Erreur: $($_.Exception.Message)" -ForegroundColor Red
}

# Test 3: Chat avec création de tâche
Write-Host "`n[3] Test CREATE_TASK..." -ForegroundColor Yellow
Write-Host "   Message: 'Crée une tâche pour finir le projet'" -ForegroundColor Gray
try {
    $body = @{
        message = "Crée une tâche pour finir le projet"
        conversationId = "test-create-task-001"
        userId = "user-test-1"
    } | ConvertTo-Json
    
    $response = Invoke-WebRequest -Uri "$baseUrl/chat" -Method Post `
        -ContentType "application/json" `
        -Body $body `
        -UseBasicParsing
    
    $result = $response.Content | ConvertFrom-Json
    Write-Host "✅ Réponse reçue (HTTP $($response.StatusCode)):" -ForegroundColor Green
    
    if ($result.toolExecutions -and $result.toolExecutions.Count -gt 0) {
        Write-Host "   ⚡ Tools exécutés:" -ForegroundColor Cyan
        $result.toolExecutions | ForEach-Object {
            Write-Host "      → $($_.toolId): $($_.result.Substring(0, [Math]::Min(60, $_.result.Length)))" -ForegroundColor Magenta
        }
    } else {
        Write-Host "   ℹ️  Pas de tool exécuté" -ForegroundColor Cyan
    }
} catch {
    Write-Host "❌ Erreur: $($_.Exception.Message)" -ForegroundColor Red
}

# Test 4: Chat avec listage des tâches
Write-Host "`n[4] Test LIST_TASKS..." -ForegroundColor Yellow
Write-Host "   Message: 'Affiche-moi les tâches'" -ForegroundColor Gray
try {
    $body = @{
        message = "Affiche-moi les tâches"
        conversationId = "test-list-tasks-001"
        userId = "user-test-2"
    } | ConvertTo-Json
    
    $response = Invoke-WebRequest -Uri "$baseUrl/chat" -Method Post `
        -ContentType "application/json" `
        -Body $body `
        -UseBasicParsing
    
    $result = $response.Content | ConvertFrom-Json
    Write-Host "✅ Réponse reçue (HTTP $($response.StatusCode)):" -ForegroundColor Green
    
    if ($result.toolExecutions -and $result.toolExecutions.Count -gt 0) {
        Write-Host "   ⚡ Tools exécutés:" -ForegroundColor Cyan
        $result.toolExecutions | ForEach-Object {
            Write-Host "      → $($_.toolId): $($_.result.Substring(0, [Math]::Min(60, $_.result.Length)))" -ForegroundColor Magenta
        }
    } else {
        Write-Host "   ℹ️  Pas de tool exécuté" -ForegroundColor Cyan
    }
} catch {
    Write-Host "❌ Erreur: $($_.Exception.Message)" -ForegroundColor Red
}

# Test 5: Chat avec création de rappel
Write-Host "`n[5] Test CREATE_REMINDER..." -ForegroundColor Yellow
Write-Host "   Message: 'Crée un rappel pour demain à 10h'" -ForegroundColor Gray
try {
    $body = @{
        message = "Crée un rappel pour demain à 10h"
        conversationId = "test-create-reminder-001"
        userId = "user-test-3"
    } | ConvertTo-Json
    
    $response = Invoke-WebRequest -Uri "$baseUrl/chat" -Method Post `
        -ContentType "application/json" `
        -Body $body `
        -UseBasicParsing
    
    $result = $response.Content | ConvertFrom-Json
    Write-Host "✅ Réponse reçue (HTTP $($response.StatusCode)):" -ForegroundColor Green
    
    if ($result.toolExecutions -and $result.toolExecutions.Count -gt 0) {
        Write-Host "   ⚡ Tools exécutés:" -ForegroundColor Cyan
        $result.toolExecutions | ForEach-Object {
            Write-Host "      → $($_.toolId): $($_.result.Substring(0, [Math]::Min(60, $_.result.Length)))" -ForegroundColor Magenta
        }
    } else {
        Write-Host "   ℹ️  Pas de tool exécuté" -ForegroundColor Cyan
    }
} catch {
    Write-Host "❌ Erreur: $($_.Exception.Message)" -ForegroundColor Red
}

Write-Host "`n======================================" -ForegroundColor Cyan
Write-Host "  FIN DES TESTS" -ForegroundColor Cyan
Write-Host "======================================" -ForegroundColor Cyan
