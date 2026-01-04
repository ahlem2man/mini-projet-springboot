# Stop all Java processes
Get-Process | Where-Object {$_.ProcessName -like "*java*"} | Stop-Process -Force -ErrorAction SilentlyContinue
Start-Sleep -Seconds 2

$rootPath = "c:\Users\ahlem\mini-projet-ia (2)\mini-projet-ia\mini-projet-ia"

# Array of services and their ports
$services = @(
    @{name="discovery-service"; port=8761},
    @{name="auth-service"; port=8081},
    @{name="task-service"; port=9091},
    @{name="reminder-service"; port=9092},
    @{name="agent-ia-service"; port=8082}
)

Write-Host "🚀 Starting all services..." -ForegroundColor Green

foreach ($service in $services) {
    $jarPath = "$rootPath\$($service.name)\target\$($service.name)-0.0.1-SNAPSHOT.jar"
    
    if (Test-Path $jarPath) {
        Write-Host "▶️  Starting $($service.name) on port $($service.port)..." -ForegroundColor Cyan
        Start-Process -NoNewWindow java -ArgumentList "-jar","$jarPath"
        Start-Sleep -Seconds 2
    } else {
        Write-Host "⚠️  JAR not found: $jarPath" -ForegroundColor Yellow
    }
}

Write-Host "⏳ Waiting for services to start..." -ForegroundColor Green
Start-Sleep -Seconds 15

Write-Host "✅ All services should be running now!" -ForegroundColor Green
Write-Host "Eureka Dashboard: http://localhost:8761" -ForegroundColor Cyan
