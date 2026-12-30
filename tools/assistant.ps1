# Installs this version of the assistant (F10) in the web project that serves Swing, then rebuilds its JAR.
param(
    [string]$Web = $(if ($env:TIMEBANK_WEB_DIR) { $env:TIMEBANK_WEB_DIR } else { 'E:\Timebank\TimeBank' }),
    [int]$Port = 8081
)
$ErrorActionPreference = 'Stop'
$swing = Split-Path -Parent $PSScriptRoot
$folders = 'src\main\java\vn\edu\timebank\assistant', 'src\test\java\vn\edu\timebank\assistant', 'src\test\resources\assistant'
if (!(Test-Path -LiteralPath (Join-Path $Web $folders[0]))) { throw "No TimeBank web project in $Web. Set TIMEBANK_WEB_DIR to its folder." }

# The key stays on this computer. The server reads this file, Git ignores it.
$key = [Net.NetworkCredential]::new('', (Read-Host 'OpenRouter key, or Enter to keep the current setting' -AsSecureString)).Password.Trim()
if ($key) {
    if ($key -notmatch '^sk-or-\S+$') { throw 'An OpenRouter key starts with sk-or-' }
    $null = New-Item -ItemType Directory -Force -Path "$Web\config"
    Set-Content -LiteralPath "$Web\config\openrouter.properties" -Value "TIMEBANK_AI_KEY=$key" -Encoding ASCII
}

# Windows locks the JAR while the server runs. Swing starts the server again on the next F6.
$server = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue | Select-Object -ExpandProperty OwningProcess -Unique
if ($server) { Get-Process -Id $server | Where-Object { $_.Name -eq 'java' } | Stop-Process -Force }

foreach ($folder in $folders) { Copy-Item -Path "$swing\$folder\*" -Destination "$Web\$folder" -Recurse -Force }
# Copies keep their old dates. Maven only recompiles sources that are newer than the last build.
Get-ChildItem -Path ($folders | ForEach-Object { Join-Path $Web $_ }) -Recurse -File | ForEach-Object { $_.LastWriteTime = Get-Date }
& "$Web\build.ps1"
Write-Host 'Assistant installed. Press F6 in NetBeans to start the server and Swing.'
