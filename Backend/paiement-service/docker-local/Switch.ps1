param([Parameter(Mandatory=$true)][ValidateSet('Docker','IntelliJ')][string]$Mode)
$ErrorActionPreference = 'Stop'
$backend = (Resolve-Path "$PSScriptRoot\..\..").Path
$compose = Join-Path $PSScriptRoot 'compose.yaml'
$ports = @(8081,8082,8083,8084,8085,8086,8096,8761)
$lock = New-Object System.Threading.Mutex($false, 'Local\FoodExpressSwitch')
try {
    try { $locked = $lock.WaitOne(180000) } catch [System.Threading.AbandonedMutexException] { $locked = $true }
    if (!$locked) { throw 'Another switch is still running.' }
    $infra = @('Paiementdb','foodexpress-keycloak-8090')
    $names = @(docker ps --format '{{.Names}}')
    if ($LASTEXITCODE) { throw 'Docker Desktop must be running.' }
    if ($Mode -eq 'IntelliJ' -and ($names -contains $infra[0]) -and ($names -contains $infra[1]) -and !(($names -like 'foodexpress-*') | Where-Object { $_ -ne 'foodexpress-keycloak-8090' })) {
        Write-Host 'Ready for IntelliJ.'
        return
    }
    foreach ($name in $infra) {
        $running = docker inspect --format '{{.State.Running}}' $name
        if ($LASTEXITCODE) { throw "Start Docker Desktop and check $name." }
        if ($running -ne 'true') {
            docker start $name
            if ($LASTEXITCODE) { throw "Cannot start $name" }
        }
    }
    $active = @(docker ps --filter 'label=com.docker.compose.project=foodexpress' --format '{{.Names}}' | Where-Object { $_ -ne 'foodexpress-keycloak-8090' })
    if ($LASTEXITCODE) { throw 'Cannot check Docker status.' }
    if ($Mode -eq 'IntelliJ') {
        if ($active.Count) {
            docker compose -f $compose stop --timeout 20 api-gateway commande-service user-service restaurant-microservice livraison-service portefeuille-service paiement-service eureka-server broker
            if ($LASTEXITCODE) { throw 'Could not release the Docker ports.' }
        }
        Write-Host 'Ready for IntelliJ.'
        return
    }
    $images = docker compose -f $compose config --images
    if ($LASTEXITCODE) { throw 'Compose configuration error.' }
    docker image inspect $images | Out-Null
    if ($LASTEXITCODE) { throw 'Build the Docker images first.' }
    $apps = @(Get-CimInstance Win32_Process -Filter "Name='java.exe'" | Where-Object {
        $_.CommandLine -and $_.CommandLine.Contains("$backend\") -and
        $_.CommandLine.Contains('idea_rt.jar') -and
        $_.CommandLine -match '\s[\w.]+\.(UserServiceApplication|RestaurantMicroserviceApplication|CommandeServiceApplication|PaiementApplication|LivraisonApplication|PortefeuilleServiceApplication|Gateway09Application|EurekaServerApplication)\s*$'
    })
    $listeners = @(Get-NetTCPConnection -State Listen | Where-Object { $ports -contains $_.LocalPort })
    foreach ($socket in $listeners) {
        if ($apps.ProcessId -contains $socket.OwningProcess) { continue }
        $owned = docker ps --filter 'label=com.docker.compose.project=foodexpress' --filter "publish=$($socket.LocalPort)" -q
        if (!$owned) { throw "Port $($socket.LocalPort) is occupied by another program. No changes made." }
    }
    foreach ($app in $apps) {
        $proc = Get-Process -Id $app.ProcessId -ErrorAction SilentlyContinue
        if ($proc -and [Math]::Abs(($proc.StartTime - $app.CreationDate).TotalSeconds) -lt 1) {
            Write-Host "Stopping IntelliJ test process $($app.ProcessId)"
            Stop-Process -InputObject $proc
            $null = $proc.WaitForExit(10000)
        }
    }
    docker compose -f $compose up -d --no-build --pull never
    if ($LASTEXITCODE) { throw 'Docker startup failed. Check docker compose ps.' }
    Write-Host 'Waiting for Eureka and the gateway...'
    $deadline = (Get-Date).AddMinutes(5)
    do {
        try {
            $appsUp = (Invoke-RestMethod http://127.0.0.1:8761/eureka/apps -Headers @{Accept='application/json'} -TimeoutSec 4).applications.application
            $registered = @($appsUp | Where-Object { $_.instance.status -contains 'UP' })
            if ($registered.Count -ge 7) {
                $health = Invoke-RestMethod http://127.0.0.1:8081/actuator/health -TimeoutSec 5
                if ($health.status -ne 'UP') { throw 'Waiting for user-service' }
                foreach ($service in 'commande-service','paiement-service') {
                    $doc = Invoke-RestMethod "http://127.0.0.1:8096/$service/v3/api-docs" -TimeoutSec 6
                    if (!$doc.openapi) { throw "Waiting for $service" }
                }
                Write-Host 'Docker ready. http://localhost:8096/swagger-ui.html'
                return
            }
        } catch { Write-Verbose $_ }
        Start-Sleep -Seconds 5
    } while ((Get-Date) -lt $deadline)
    throw 'Some services are not ready yet. Check docker compose logs.'
} finally {
    if ($locked) { $lock.ReleaseMutex() }
    $lock.Dispose()
}
