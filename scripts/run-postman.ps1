# Chay tu dong toan bo collection Postman bang newman (can Node.js). Windows PowerShell.
# Dung: .\scripts\run-postman.ps1 [local|vps]   (mac dinh: local)
param([string]$Target = 'local')
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..\tests\postman')

$envFile = "OLP-$Target.postman_environment.json"
if (-not (Test-Path $envFile)) { throw "Khong co $envFile (dung: local | vps)" }

$pw = $env:ADMIN_PASSWORD
if (-not $pw -and (Test-Path ..\..\.env)) {
  $line = Get-Content ..\..\.env | Where-Object { $_ -match '^ADMIN_PASSWORD=' } | Select-Object -First 1
  if ($line) { $pw = $line.Substring('ADMIN_PASSWORD='.Length) }
}
if (-not $pw) { throw 'Thieu ADMIN_PASSWORD (dat bien moi truong hoac co .env o thu muc goc)' }

New-Item -ItemType Directory -Force reports | Out-Null
npx --yes -p newman -p newman-reporter-htmlextra newman run OLP.postman_collection.json `
  -e $envFile `
  --env-var "adminPassword=$pw" `
  --delay-request 300 `
  --timeout-request 15000 `
  --reporters cli,htmlextra,junit `
  --reporter-htmlextra-export reports/report.html `
  --reporter-junit-export reports/junit.xml
if ($LASTEXITCODE -ne 0) { throw 'Co test that bai - xem tests/postman/reports/report.html' }
Write-Host 'PASS toan bo. Bao cao: tests/postman/reports/report.html'
