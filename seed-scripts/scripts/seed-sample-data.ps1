# Nap du lieu mau vao Postgres cua du an (Windows PowerShell). CHI DUNG DE TEST.
# Dung: .\scripts\seed-sample-data.ps1   (chay tu thu muc goc du an, stack da len it nhat 1 lan)
$ErrorActionPreference = 'Stop'
$here = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$sqlDir = Join-Path $here 'infra\sample-data'
$envFile = $null
foreach ($d in @((Get-Location).Path, $here, (Join-Path $here '..'), (Join-Path $here '..\..'))) {
  if (Test-Path (Join-Path $d '.env')) { $envFile = (Resolve-Path (Join-Path $d '.env')).Path; break }
}
if (-not $envFile) { throw 'Khong thay .env (chay lenh tu thu muc goc du an, noi co file .env)' }

$container = if ($env:PG_CONTAINER) { $env:PG_CONTAINER } else { 'olp-postgres' }
$envMap = @{}
Get-Content $envFile | ForEach-Object { if ($_ -match '^\s*([A-Z_]+)=(.*)$') { $envMap[$Matches[1]] = $Matches[2] } }
$user = $envMap['POSTGRES_USER']; $pass = $envMap['POSTGRES_PASSWORD']

if (-not (docker ps --format '{{.Names}}' | Select-String -SimpleMatch -Quiet $container)) {
  throw "Container $container chua chay. Chay: docker compose up -d postgres"
}

$jobs = @(
  @('user_db','01_user_db.sql'), @('course_db','02_course_db.sql'),
  @('enrollment_db','03_enrollment_db.sql'), @('progress_db','04_progress_db.sql'),
  @('assessment_db','05_assessment_db.sql'), @('notification_db','06_notification_db.sql')
)
foreach ($j in $jobs) {
  Write-Host ">> $($j[1]) -> $($j[0])"
  Get-Content -Raw (Join-Path $sqlDir $j[1]) |
    docker exec -i -e PGPASSWORD=$pass $container psql -v ON_ERROR_STOP=1 -q -U $user -d $j[0]
  if ($LASTEXITCODE -ne 0) { throw "Loi khi nap $($j[1])" }
}
Write-Host 'XONG. Dang nhap thu: hv_an / Passw0rd1'
