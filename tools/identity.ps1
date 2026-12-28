# Run in a separate PowerShell process. Uses a disposable PostgreSQL cluster under .runtime.
param([switch]$Offline, [switch]$Demo, [switch]$WithBrowser, [switch]$DemoF08, [switch]$DemoF10, [switch]$DemoF15, [int]$Port = 8080,
      [string]$PgBin = 'C:\Program Files\PostgreSQL\17\bin')
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\project-env.ps1"
if ($DemoF10 -or $DemoF15) { $Demo = $true }
if ($DemoF08 -and !$Demo) { throw "Use -DemoF08 with -Demo only" }
if ($Port -lt 1 -or $Port -gt 65535) { throw 'Invalid HTTP port' }
$base = Join-Path $env:TEMP ('identity-' + [guid]::NewGuid().ToString('N'))
$data = Join-Path $base 'data'
$pw = Join-Path $base 'password'
$listener = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback,0)
$listener.Start()
$dbPort = $listener.LocalEndpoint.Port
$listener.Stop()
function Invoke-IdentitySql([string]$File) {
    & "$PgBin\psql.exe" -X -v ON_ERROR_STOP=1 -q -1 -f $File
    if ($LASTEXITCODE) { throw "Failed to run $File" }
}
function Invoke-IdentityStatement([string]$Sql) {
    $Sql | & "$PgBin\psql.exe" -X -v ON_ERROR_STOP=1 -q
    if ($LASTEXITCODE) { throw 'Failed to set up or verify the temporary database' }
}

Push-Location -LiteralPath $project
$started = $false
try {
    $null = New-Item -ItemType Directory -Path $base
    $env:PGHOSTADDR = $env:PGSERVICE = $env:PGOPTIONS = $null
    $env:PGHOST = '127.0.0.1'
    $env:PGPORT = "$dbPort"
    $env:PGCLIENTENCODING = 'UTF8'
    $env:PGDATABASE = 'postgres'
    $env:PGUSER = 'tb_migrator'
    $env:PGPASSWORD = [guid]::NewGuid().ToString('N')
    [IO.File]::WriteAllText($pw,$env:PGPASSWORD)
    & "$PgBin\initdb.exe" --no-locale -E UTF8 -A scram-sha-256 -U $env:PGUSER --pwfile=$pw -D $data --no-sync
    if ($LASTEXITCODE) { throw 'initdb failed' }
    Remove-Item -LiteralPath $pw
    & "$PgBin\pg_ctl.exe" start -D $data -l "$base\server.log" -o "-h 127.0.0.1 -p $dbPort -F" -w -t 25
    if ($LASTEXITCODE) { throw 'PostgreSQL failed to start' }
    $started = $true
    Invoke-IdentitySql 'ops/create_groups.sql'
    Get-ChildItem -File 'src\main\resources\db\migration\V*.sql' |
        Sort-Object { [int]($_.Name.Split('_')[0].Substring(1)) } |
        ForEach-Object {
            Write-Output $_.Name
            if (!$Demo -and $_.Name.StartsWith('V9__')) {
                Invoke-IdentitySql 'tests/before-v9.sql'
            }
            Invoke-IdentitySql $_.FullName
        }
    Invoke-IdentitySql 'ops/grants.sql'
    if ($DemoF08) { Invoke-IdentitySql "tests/demo-f08.sql" }
    $env:BUSINESS_DB_URL = "jdbc:postgresql://127.0.0.1:$dbPort/postgres"
    $env:BUSINESS_DB_USER = 'tb_app_test'
    $env:BUSINESS_DB_PASSWORD = [guid]::NewGuid().ToString('N')
    $env:JWT_SECRET = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
    # Disposable database only. Never reuse the signing key for document encryption.
    $keyBytes = New-Object byte[] 32
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($keyBytes) } finally { $rng.Dispose() }
    $env:CREDENTIAL_KEY_BASE64 = [Convert]::ToBase64String($keyBytes)
    $env:TIMEBANK_CREDENTIAL_DEMO = 'true'
    $env:PROOF_DB_USER = 'tb_signer_test'
    $env:PROOF_DB_PASSWORD = [guid]::NewGuid().ToString('N')
    Invoke-IdentityStatement "CREATE ROLE tb_signer_test LOGIN PASSWORD '$env:PROOF_DB_PASSWORD' IN ROLE tb_signer;"
    $env:PROOF_CHECKPOINT_DIR = (New-Item -ItemType Directory -Path "$base\heads").FullName
    $demoKeys = & "$env:JAVA_HOME\bin\java.exe" tools/DemoProofKey.java
    if ($LASTEXITCODE -or $demoKeys.Count -ne 2) { throw 'Demo key generation failed' }
    $env:PROOF_KEY_ID = 'demo-v1'
    $env:PROOF_PRIVATE_KEY = $demoKeys[0]
    $env:PROOF_PUBLIC_KEYS = 'demo-v1:' + $demoKeys[1]
    if ($DemoF10) {
        Invoke-IdentitySql 'src/test/resources/assistant/jobs.sql'
        Invoke-IdentitySql 'tests/demo-f10.sql'
    }
    if (!$Demo) {
        $env:TIMEBANK_AI_ENABLED = 'false'
        $env:TIMEBANK_EMBED_URL = $null
    }
    # Real emails only in the demo, and only after Cai_Gmail.cmd has saved the Gmail sender. Tests never send any.
    $env:MAIL_MODE = if ($Demo -and (Test-Path 'config\mail.properties')) { 'smtp' } else { 'console' }
    $env:SPRING_PROFILES_ACTIVE = $null
    $env:SPRING_FLYWAY_ENABLED = 'false'
    $env:SPRING_SQL_INIT_MODE = 'never'
    $env:APP_BASE_URL = "http://127.0.0.1:$Port"
    Invoke-IdentityStatement "CREATE ROLE tb_app_test LOGIN PASSWORD '$env:BUSINESS_DB_PASSWORD' IN ROLE tb_backend;"
    if (!$Demo) {
        foreach ($name in 'scenarios','ledger','trust','review','slot','v37','accept','community','dispute','flow','matching','contract','v42','reward','rating','assistant','notifications','notifications-rules','v49','v50') {
            & "$PgBin\psql.exe" -X -v ON_ERROR_STOP=1 -q -f "tests/$name.sql"
            if ($LASTEXITCODE) { throw "$name failed" }
        }
        Invoke-IdentitySql 'tests/identity.sql'
        Invoke-IdentitySql 'tests/roles.sql'
        Invoke-IdentityStatement 'create database assistant_test template postgres;'
        $env:PGDATABASE = 'assistant_test'
        Invoke-IdentitySql 'src/test/resources/assistant/jobs.sql'
        $env:TB_ASSISTANT_URL = "jdbc:postgresql://127.0.0.1:$dbPort/assistant_test"
        $env:PGDATABASE = 'postgres'
        Invoke-IdentityStatement 'create database example_test;'
        $env:PGDATABASE = 'example_test'
        & "$PgBin\psql.exe" -X -q -v ON_ERROR_STOP=1 -f 'src/test/resources/example-postgres.sql'
        if ($LASTEXITCODE) { throw 'Example setup failed' }
        Invoke-IdentityStatement 'grant usage on schema tb to tb_app_test; grant select on tb.skill to tb_app_test;'
        $env:TB_EXAMPLE_URL = "jdbc:postgresql://127.0.0.1:$dbPort/example_test"
        $env:TB_EXAMPLE_USER = $env:BUSINESS_DB_USER
        $env:TB_EXAMPLE_PASSWORD = $env:BUSINESS_DB_PASSWORD
        $env:PGDATABASE = 'postgres'
    }

    if ($DemoF15) { Invoke-IdentitySql 'tests/demo-f15.sql' }
    $migratorPassword = $env:PGPASSWORD
    $env:PGPASSWORD = $null
    if ($Demo) {
        if (!(Test-Path 'target\timebank.jar')) { & "$project\build.ps1" -Offline:$Offline }
        if ($DemoF10) { Write-Host 'F10 demo: nam@demo.test, an@demo.test, ha@demo.test / TrangThai123' }
        if ($DemoF15) { Write-Host 'F15: mai@demo.test | bao@demo.test | admin@demo.test / TrangThai123' }
        Write-Host $(if ($env:MAIL_MODE -eq 'smtp') { 'Mail: Gmail' } else { 'Mail: see [DEV MAIL] below. Run Cai_Gmail.cmd to send real emails' })
        Write-Host "TimeBank  $env:APP_BASE_URL  |  Ctrl+C to stop"
        & "$env:JAVA_HOME\bin\java.exe" -jar target\timebank.jar "--server.port=$Port" "--server.address=127.0.0.1"
        if ($LASTEXITCODE) { throw 'Demo failed' }
    } else {
        & "$project\build.ps1" -Offline:$Offline -IdentityTests
        & "$project\tests\verify-jar.ps1" -LogDir $base -WithBrowser:$WithBrowser
        $env:PGPASSWORD = $migratorPassword
        Invoke-IdentitySql 'tests/identity-after.sql'
    }
} finally {
    Pop-Location
    if ($started) {
        & "$PgBin\pg_ctl.exe" stop -D $data -m fast -w
        $started = $LASTEXITCODE -ne 0
    }
    $path = (Resolve-Path -LiteralPath $base).Path
    if (!$started -and $path -eq [IO.Path]::GetFullPath($base) -and
        (Split-Path $path -Parent) -eq (Resolve-Path -LiteralPath "$project\.runtime\tmp").Path -and
        (Split-Path $path -Leaf) -match '^identity-[a-f0-9]{32}$' -and
        !(Test-Path -LiteralPath "$data\postmaster.pid")) {
        Remove-Item -LiteralPath $path -Recurse -Force
    }
}
