# Run from the folder containing docker-compose.yml
$ErrorActionPreference = 'Stop'
$routes = @{
    'user.notifications.queue'     = @('livraison.assignee','livraison.demarree','livraison.terminee','paiement.accepte','paiement.refuse','commande.annulee','portefeuille.bloque')
    'commande.paiement.queue'       = @('paiement.*')
    'commande.livraison.queue'      = @('livraison.*')
    'restaurant.commande.queue'     = @('commande.creee')
    'restaurant.events.queue'       = @('produit.updated','restaurant.updated')
    'livraison.commande.queue'      = @('commande.confirmee')
    'livraison.notifications.queue' = @('livraison.assignee','livraison.terminee')
    'paiement.commande.queue'       = @('commande.annulee')
    'portefeuille.livraison.queue'  = @('livraison.terminee')
    'portefeuille.rembourse.queue'  = @('paiement.rembourse')
    'portefeuille.utilisateur.queue'= @('utilisateur.valide')
}
$queues = docker compose exec -T rabbitmq rabbitmqctl -q list_queues name consumers messages durable
if ($LASTEXITCODE) { throw 'RabbitMQ indisponible' }
$bindings = docker compose exec -T rabbitmq rabbitmqctl -q list_bindings source_name destination_name routing_key
if ($LASTEXITCODE) { throw 'Lecture des bindings impossible' }
$queues
$issues = @()
foreach ($name in $routes.Keys) {
    $row = $queues | Where-Object { ($_ -split '\s+')[0] -eq $name }
    if (!$row) { $issues += "File absente : $name" }
    elseif (($row -split '\s+')[1] -eq '0') { $issues += "Aucun consommateur : $name" }
    elseif (($row -split '\s+')[3] -ne 'true') { $issues += "File non durable : $name" }
    foreach ($key in $routes[$name]) {
        if (!($bindings | Where-Object { (($_ -split '\s+') -join ' ') -eq "foodexpress.events $name $key" })) {
            $issues += "Binding absent : $key -> $name"
        }
    }
}
if ($issues.Count) { throw ($issues -join [Environment]::NewLine) }
Write-Output 'OK - 11 files durables avec consommateurs et bindings attendus.'
