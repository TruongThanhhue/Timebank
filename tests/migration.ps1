# Checks migrations on a disposable PostgreSQL cluster: clean install, rollback of a half-run migration, upgrade from V7 and V8.
# Usage: powershell.exe -NoProfile -File .\tests\migration.ps1 [-PgBin <dir>] [-Replay]
# -Replay also fails when an old migration can be run twice and silently changes a finished schema (known risk R12).
param([string]$PgBin = 'C:\Program Files\PostgreSQL\17\bin', [switch]$Replay)
$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $PSScriptRoot
$base = Join-Path (Join-Path $project '.runtime') ('migration-' + [guid]::NewGuid().ToString('N'))
$data = Join-Path $base 'data'
$listener = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback,0)
$listener.Start()
$port = $listener.LocalEndpoint.Port
$listener.Stop()

function Get-Tool([string]$Name) { Join-Path $PgBin $Name }
# Returns $true when psql succeeds. Error text is hidden because some calls must fail.
function Test-Sql([string]$Database, [string[]]$Options) {
    $ErrorActionPreference = 'Continue'
    & (Get-Tool 'psql') -X -v ON_ERROR_STOP=1 -q -1 -d $Database @Options 2>$null | Out-Null
    $LASTEXITCODE -eq 0
}
function Invoke-Sql([string]$Database, [string]$File) {
    & (Get-Tool 'psql') -X -v ON_ERROR_STOP=1 -q -1 -d $Database -f $File | Out-Null
    if ($LASTEXITCODE) { throw "Failed to run $File on $Database" }
}
# Whole database as text. Lines starting with \restrict carry a random token.
function Get-Dump([string]$Database, [string[]]$Options = @()) {
    $text = & (Get-Tool 'pg_dump') --no-owner -d $Database @Options
    if ($LASTEXITCODE) { throw "pg_dump failed on $Database" }
    ($text | Where-Object { $_ -notmatch '^\\(un)?restrict' }) -join "`n"
}
function New-Database([string]$Name) {
    & (Get-Tool 'createdb') $Name
    if ($LASTEXITCODE) { throw "createdb $Name failed" }
}
# Runs each migration with an error added at its end, checks nothing is left behind, then runs it for real.
function Update-WithFailures([string]$Database, $Files) {
    foreach ($file in $Files) {
        $before = Get-Dump $Database
        if (Test-Sql $Database @('-f',$file.FullName,'-c','SELECT 1/0')) { throw "$($file.Name): injected error was ignored" }
        if ((Get-Dump $Database) -cne $before) { throw "$($file.Name): rollback left changes behind" }
        Invoke-Sql $Database $file.FullName
    }
}

$files = @(Get-ChildItem -File (Join-Path $project 'src/main/resources/db/migration/V*__*.sql') |
    Sort-Object { [int]($_.Name.Split('_')[0].Substring(1)) })
for ($i = 0; $i -lt $files.Count; $i++) {
    if (!$files[$i].Name.StartsWith("V$($i + 1)__")) { throw "Missing or duplicate migration number at V$($i + 1)" }
}
$saved = @{}
foreach ($name in 'PGHOST','PGPORT','PGUSER','PGDATABASE','PGCLIENTENCODING','PGOPTIONS','PGSERVICE','PGHOSTADDR','PGPASSWORD') {
    $saved[$name] = [Environment]::GetEnvironmentVariable($name)
    Remove-Item "Env:$name" -ErrorAction SilentlyContinue
}
$started = $false
Push-Location -LiteralPath $project
try {
    $null = New-Item -ItemType Directory -Force -Path $base
    $env:PGHOST = '127.0.0.1'; $env:PGPORT = "$port"; $env:PGUSER = 'tb_migrator'; $env:PGDATABASE = 'postgres'
    $env:PGCLIENTENCODING = 'UTF8'; $env:PGOPTIONS = '-c client_min_messages=warning'
    # Loopback only, random port, deleted below: trust authentication is enough here.
    & (Get-Tool 'initdb') --no-locale -E UTF8 -A trust -U tb_migrator -D $data --no-sync | Out-Null
    if ($LASTEXITCODE) { throw 'initdb failed' }
    & (Get-Tool 'pg_ctl') start -D $data -l (Join-Path $base 'server.log') -o "-h 127.0.0.1 -p $port -F" -w -t 25 | Out-Null
    if ($LASTEXITCODE) { throw 'PostgreSQL failed to start' }
    $started = $true
    Invoke-Sql 'postgres' 'ops/create_groups.sql'

    New-Database 'clean'
    Update-WithFailures 'clean' $files
    $schema = Get-Dump 'clean' @('--schema-only')
    Write-Output "PASS clean install V1 to V$($files.Count), every migration rolls back completely"

    foreach ($from in 7, 8) {
        $name = "old$from"
        New-Database $name
        $files | Select-Object -First $from | ForEach-Object { Invoke-Sql $name $_.FullName }
        if ($from -eq 8) { Invoke-Sql $name 'tests/before-v9.sql' }
        Invoke-Sql $name 'tests/migration-old.sql'
        $rest = $files | Select-Object -Skip $from
        if ($from -eq 7) { Update-WithFailures $name $rest }
        else { $rest | ForEach-Object { Invoke-Sql $name $_.FullName } }
        Invoke-Sql $name 'tests/migration-after.sql'
        if ((Get-Dump $name @('--schema-only')) -cne $schema) { throw "Schema upgraded from V$from differs from a clean install" }
        Invoke-Sql $name 'ops/grants.sql'
        $grants = Get-Dump $name @('--schema-only')
        Invoke-Sql $name 'ops/grants.sql'
        if ((Get-Dump $name @('--schema-only')) -cne $grants) { throw 'ops/grants.sql is not repeatable' }
        Write-Output "PASS upgrade from V$from keeps coins, contracts and ledger"
    }

    if ($Replay) {
        $unsafe = @()
        foreach ($file in $files) {
            & (Get-Tool 'createdb') -T clean again
            if ((Test-Sql 'again' @('-f',$file.FullName)) -and (Get-Dump 'again' @('--schema-only')) -cne $schema) { $unsafe += $file.Name }
            & (Get-Tool 'dropdb') again
        }
        if ($unsafe) { throw "Running these again succeeds and rolls the schema back to an older version: $($unsafe -join ', ')" }
        Write-Output 'PASS old migrations refuse to run twice'
    }
} finally {
    if ($started) { & (Get-Tool 'pg_ctl') stop -D $data -m fast -w | Out-Null; $started = $LASTEXITCODE -ne 0 }
    Pop-Location
    foreach ($name in $saved.Keys) {
        if ($null -eq $saved[$name]) { Remove-Item "Env:$name" -ErrorAction SilentlyContinue }
        else { Set-Item "Env:$name" $saved[$name] }
    }
    if (!$started -and (Split-Path $base -Leaf) -match '^migration-[a-f0-9]{32}$' -and (Test-Path -LiteralPath $base)) {
        Remove-Item -LiteralPath $base -Recurse -Force
    }
}
