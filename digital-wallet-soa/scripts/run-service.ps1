param(
    [Parameter(Mandatory=$true)]
    [ValidateSet('api-gateway','authentication-service','user-service','wallet-service','transaction-service','payment-service','notification-service','reporting-service')]
    [string]$Service
)

$projectRoot = Split-Path -Parent $PSScriptRoot
Set-Location -LiteralPath $projectRoot
. (Join-Path $PSScriptRoot 'load-local-env.ps1')
& mvn -f backend/pom.xml -pl $Service spring-boot:run
