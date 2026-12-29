param([string]$Ip, [switch]$Stop)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (!$Ip) {
    $Ip = Get-NetIPAddress -AddressFamily IPv4 -InterfaceAlias Wi-Fi |
        Where-Object AddressState -eq Preferred | Select-Object -First 1 -ExpandProperty IPAddress
}
if ($Ip -notmatch '^(10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.)' -or
    !(Get-NetIPAddress -IPAddress $Ip -AddressFamily IPv4)) { throw 'Adresse IPv4 locale privee requise.' }
$origin = "https://$($Ip):4443"
if (!$Stop) {
    $ssl = 'C:\Program Files\Git\usr\bin\openssl.exe'
    if (!(Test-Path $ssl)) { $ssl = (Get-Command openssl).Source }
    New-Item -ItemType Directory -Force .mobile | Out-Null
    $renew = $false
    if (Test-Path .mobile/phone.crt) {
        & $ssl x509 -in .mobile/phone.crt -noout -checkend 86400 | Out-Null
        $renew = $LASTEXITCODE -ne 0
    }
    if ($renew -or !(Test-Path .mobile/phone.key) -or !(Test-Path .mobile/phone.crt) -or
        !(Test-Path .mobile/ip) -or (Get-Content .mobile/ip) -ne $Ip) {
        & $ssl req -x509 -newkey ec -pkeyopt ec_paramgen_curve:P-256 -nodes -days 30 -subj "/CN=$Ip" -addext "subjectAltName=IP:$Ip" -addext "basicConstraints=critical,CA:FALSE" -addext "extendedKeyUsage=serverAuth" -keyout .mobile/phone.key -out .mobile/phone.crt
        if ($LASTEXITCODE) { throw 'Erreur OpenSSL' }
        Set-Content .mobile/ip $Ip
    }
    & $ssl x509 -in .mobile/phone.crt -noout -fingerprint -sha256
}
# Modifier uniquement les redirections de ce client dans le realm deja importe.
$kc = 'http://localhost:8090'
$login = @{client_id='admin-cli';grant_type='password'
    username=(docker compose exec -T keycloak printenv KC_BOOTSTRAP_ADMIN_USERNAME)
    password=(docker compose exec -T keycloak printenv KC_BOOTSTRAP_ADMIN_PASSWORD)}
$token = Invoke-RestMethod -Method Post -Uri "$kc/realms/master/protocol/openid-connect/token" -Body $login
$h = @{Authorization="Bearer $($token.access_token)"}
$url = "$kc/admin/realms/foodexpress/clients"
$client = @(Invoke-RestMethod -Uri "$($url)?clientId=foodexpress-client" -Headers $h)[0]
if (!$client.id) { throw 'Client absent' }
$old = if (Test-Path .mobile/origin) { Get-Content .mobile/origin } else { $origin }
$uris = @($client.redirectUris | Where-Object { $_ -ne "$old/*" -and $_ -ne "$origin/*" })
if (!$Stop) { $uris += "$origin/*" }
if ('+' -notin $client.webOrigins) { throw 'Verifier les origines Keycloak du client.' }
Invoke-RestMethod -Method Put -Uri "$url/$($client.id)" -Headers $h -ContentType application/json -Body (@{redirectUris=$uris}|ConvertTo-Json)
if ($Stop) {
    docker compose up -d --no-deps --wait frontend
} else {
    Set-Content .mobile/origin $origin
    $env:MOBILE_IP = $Ip
    docker compose -f docker-compose.yml -f compose.mobile.yml up -d --no-deps --force-recreate --wait frontend
    if ($LASTEXITCODE) { throw 'Erreur Docker' }
    Write-Output $origin
}
