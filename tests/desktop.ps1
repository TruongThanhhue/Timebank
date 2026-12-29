# Checks the standalone demo on Windows with the Run goals from nbactions.xml.
# first run, killed without warning, second run keeps the data, closing the window stops PostgreSQL.
# Usage: powershell.exe -NoProfile -File .\tests\desktop.ps1
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path -Parent $PSScriptRoot)
$run = ([xml](Get-Content nbactions.xml -Raw -Encoding UTF8)).actions.action | Where-Object { $_.actionName -eq 'run' }
$run.properties.'exec.vmArgs' += ' -Dtimebank.demo=true'
$options = @($run.properties.ChildNodes | ForEach-Object { '"-D{0}={1}"' -f $_.Name, $_.InnerText }) + $run.goals.goal
$api = 'http://127.0.0.1:8080/api/v1/auth/'
$account = '{"email":"desktop@example.test","password":"TrangThai123"}'

function Get-App { Get-CimInstance Win32_Process -Filter "Name='java.exe'" | Where-Object { $_.CommandLine -match ' vn\.edu\.timebank\.desktop\.DesktopApp' -and $_.CommandLine -notmatch 'classworlds' } }
function Get-Database { Get-Process postgres -ErrorAction SilentlyContinue | Where-Object { $_.Path -like "$PWD\.runtime\netbeans\*" } }
function Send-Json([string]$Path, [string]$Json) { Invoke-RestMethod ($api + $Path) -Method Post -ContentType 'application/json' -Body $Json -TimeoutSec 10 }
function Start-App {
    $clock = [Diagnostics.Stopwatch]::StartNew()
    Start-Process mvn.cmd -ArgumentList $options -NoNewWindow
    while ($clock.Elapsed.TotalMinutes -lt 3) {
        Start-Sleep 1
        try { Send-Json 'login' '{"email":"mai@demo.test","password":"TrangThai123"}' | Out-Null; "Ready after $([int]$clock.Elapsed.TotalSeconds)s"; return } catch { }
    }
    throw 'The app did not start'
}
function Wait-Stopped {
    foreach ($i in 1..40) { if (!(Get-App) -and !(Get-Database)) { return }; Start-Sleep -Milliseconds 500 }
    throw 'The app or PostgreSQL is still running'
}

Start-App
Send-Json 'register' $account | Out-Null
Get-App | ForEach-Object { Stop-Process -Id $_.ProcessId -Force }
Start-Sleep 2
"Killed. PostgreSQL processes left: $(@(Get-Database).Count)"
Start-App
Send-Json 'login' $account | Out-Null
'The new account is still there'
$window = Get-Process java | Where-Object { $_.MainWindowTitle -like '*TimeBank*' }
if (!$window) { throw 'The login window is not on the screen' }
$window.CloseMainWindow() | Out-Null
Wait-Stopped
'Closing the window stopped the server and PostgreSQL'
