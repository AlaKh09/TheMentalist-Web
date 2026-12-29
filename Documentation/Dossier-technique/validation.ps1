param([switch]$Panne, [long]$CommandeId)
$ErrorActionPreference='Stop'
Push-Location "$PSScriptRoot/../.."
try {
$ErrorActionPreference='Stop'
$realm=Get-Content -Raw keycloak/foodexpress-realm.json|ConvertFrom-Json
function Get-DemoHeader($user){
 $pass=($realm.users|Where-Object username -eq $user).credentials.value
 $t=Invoke-RestMethod -Method Post -Uri 'http://localhost:8090/realms/foodexpress/protocol/openid-connect/token' -Body @{grant_type='password';client_id='foodexpress-client';username=$user;password=$pass} -TimeoutSec 12
 @{Authorization="Bearer $($t.access_token)"}
}
$base='http://127.0.0.1:8096'
$admin=Get-DemoHeader admin1
$client=Get-DemoHeader client1


function Test-Code($path,$headers,$expected,$method='Get') {
    try {
        $status=(Invoke-WebRequest -UseBasicParsing -Uri "$base$path" -Headers $headers -Method $method -TimeoutSec 15).StatusCode
    } catch {
        if (!$_.Exception.Response) { throw }
        $status=[int]$_.Exception.Response.StatusCode
    }
    Write-Output "$method $path HTTP $status"
    if ($status -ne $expected) {throw "Code attendu $expected"}
}
Test-Code /api/livraisons @{} 401
Test-Code /api/livraisons $client 403
Test-Code /api/livraisons $admin 200
Test-Code /livraison-service/v3/api-docs @{} 200
Test-Code /api/portefeuilles @{} 401
Test-Code /api/portefeuilles $client 403
Test-Code /api/portefeuilles $admin 200
& ./check-rabbitmq.ps1
if ($CommandeId) {
    $order=Invoke-RestMethod "$base/api/commandes/$CommandeId" -Headers $admin
    $delivery=@((Invoke-RestMethod "$base/api/livraisons" -Headers $admin) | Where-Object commandeId -eq $CommandeId)
    if ($delivery.Count -ne 1 -or $delivery[0].statut -ne 'LIVREE' -or $order.statut -ne 'LIVREE') { throw 'Livraison ou commande non finalisée' }
    $payment=Invoke-RestMethod "$base/api/paiements?commandeId=$CommandeId" -Headers $admin
    if ($order.modePaiement -ne 'EN_LIGNE_SIMULE' -or @($payment).Count -ne 1 -or $payment[0].statut -notin 'ACCEPTE','PAYE' -or $payment[0].montant -ne $order.montantTotal) {throw 'Paiement en ligne à vérifier'}
    $driverId=$delivery[0].livreur.id
    $transactions=Invoke-RestMethod "$base/api/portefeuilles/$driverId/transactions" -Headers $admin
    $gains=@($transactions | Where-Object { $_.livraisonId -eq $delivery[0].id -and $_.type -eq 'GAIN_LIVRAISON' })
    $expected=[math]::Round([decimal]$order.montantTotal * [decimal]0.05, 3, [MidpointRounding]::AwayFromZero)
    if ($gains.Count -ne 1 -or [decimal]$gains[0].montant -ne $expected) {throw 'Gain absent, dupliqué ou incorrect'}
    Write-Output "Commande $CommandeId, livraison $($delivery[0].id), gain unique de $expected DT pour le livreur $driverId"
}
if ($Panne) {
    # La commande de test doit rester inexistante. Ne jamais utiliser un identifiant réel.
    $id=2147483646
    Test-Code "/api/commandes/$id" $admin 404
    $route="/api/livraisons/commande/$id"
    Test-Code $route $admin 404 Post
    try {
        docker compose stop -t 12 commande-service
        if ($LASTEXITCODE) {throw 'Arrêt impossible'}
        Test-Code $route $admin 503 Post
    } finally {
        docker compose up -d --wait --wait-timeout 180 --no-build --pull never --no-deps commande-service
        if ($LASTEXITCODE) {throw 'Vérifier commande-service'}
    }
    for ($i=0; $i -lt 20; $i++) {
        try {
            Test-Code "/api/commandes/$id" $admin 404
            Test-Code $route $admin 404 Post
            break
        } catch {
            if ($i -eq 19) {throw}
            Start-Sleep 5
        }
    }
}
} finally { Pop-Location }

