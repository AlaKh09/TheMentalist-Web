param([string]$Maven = "$PSScriptRoot\..\mvnw.cmd")
$ErrorActionPreference = 'Stop'
$backend = (Resolve-Path "$PSScriptRoot\..\..").Path
$stage = Join-Path $backend 'paiement-service\target\docker-local'
$services = 'eureka-server','api-gateway','commande-service','user-service','restaurant-microservice','livraison-service','portefeuille-service','paiement-service'
New-Item -ItemType Directory -Force $stage | Out-Null
$modules = foreach ($service in $services) {
    $folder = Join-Path $stage $service
    New-Item -ItemType Directory -Force $folder | Out-Null
    Copy-Item -LiteralPath "$backend\$service\pom.xml" -Destination $folder -Force
    if (Test-Path "$folder\src") {
        $old = (Resolve-Path "$folder\src").Path
        if ($old -ne "$stage\$service\src") { throw "Unexpected staging path $old" }
        Remove-Item -LiteralPath $old -Recurse -Force
    }
    Copy-Item -LiteralPath "$backend\$service\src" -Destination $folder -Recurse
    "<module>$service</module>"
}
"<project><modelVersion>4.0.0</modelVersion><groupId>local</groupId><artifactId>docker-build</artifactId><version>1</version><packaging>pom</packaging><modules>$modules</modules></project>" | Set-Content "$stage\pom.xml" -Encoding ASCII
& $Maven -B -f "$stage\pom.xml" -fae clean package '-Dmaven.test.skip=true'
if ($LASTEXITCODE) { throw 'Maven package failed' }
foreach ($service in $services) {
    $jar = @(Get-ChildItem "$stage\$service\target\*.jar")
    if ($jar.Count -ne 1) { throw "Expected one jar for $service" }
    $output = "$stage\images\$service"
    New-Item -ItemType Directory -Force $output | Out-Null
    Copy-Item -LiteralPath $jar[0].FullName -Destination "$output\app.jar" -Force
    Copy-Item -LiteralPath "$PSScriptRoot\Dockerfile" -Destination $output -Force
    Copy-Item -LiteralPath "$HOME\.m2\repository\com\h2database\h2\2.4.240\h2-2.4.240.jar" -Destination "$output\h2.jar" -Force
}
