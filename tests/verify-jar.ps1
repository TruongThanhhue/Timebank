# Called only by tools/identity.ps1 against its isolated, loopback-only PostgreSQL instance.
param([Parameter(Mandatory)][string]$LogDir, [switch]$WithBrowser)
$ErrorActionPreference = 'Stop'
if ($env:BUSINESS_DB_USER -ne 'tb_app_test' -or $env:MAIL_MODE -ne 'console' -or
    $env:BUSINESS_DB_URL -notmatch '^jdbc:postgresql://127\.0\.0\.1:\d+/postgres$') {
    throw 'A disposable identity database is required'
}
$socket = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback,0)
$socket.Start()
$httpPort = $socket.LocalEndpoint.Port
$socket.Stop()
$url = "http://127.0.0.1:$httpPort"
$env:APP_BASE_URL = $url

function Invoke-IdentityRequest([string]$Path,[hashtable]$Body) {
    $json = [Text.Encoding]::UTF8.GetBytes(($Body | ConvertTo-Json -Compress))
    Invoke-RestMethod -Method Post -Uri "$url/api/v1/auth/$Path" -Body $json -ContentType 'application/json' -TimeoutSec 10
}

$server = $null
try {
    $server = Start-Process -FilePath "$env:JAVA_HOME\bin\java.exe" -WindowStyle Hidden -PassThru -WorkingDirectory $project -ArgumentList @(
        '-jar','target\timebank.jar',"--server.port=$httpPort",'--server.address=127.0.0.1'
    ) -RedirectStandardOutput "$LogDir\jar.out" -RedirectStandardError "$LogDir\jar.err"
    $ready = $false
    for ($i = 0; $i -lt 150 -and !$server.HasExited; $i++) {
        if (Select-String -Quiet -LiteralPath "$LogDir\jar.out" -Pattern 'Started TimeBankApplication') {
            $ready = $true
            break
        }
        Start-Sleep -Milliseconds 300
    }
    if (!$ready) { throw 'Packaged JAR did not start' }
    $html = (Invoke-WebRequest -UseBasicParsing -Uri "$url/" -TimeoutSec 10).Content
    if ($html -notmatch 'id="credentials"') { throw 'Missing login form' }
    $user = @{email='jar@example.test';password=[guid]::NewGuid().ToString('N')+'Az1'}
    $id = (Invoke-IdentityRequest 'register' $user).memberId
    $null = Invoke-IdentityRequest 'password/forgot' @{email=$user.email}
    # The mail is sent on its own thread after the reply, so the link can reach the log a moment later.
    $link = [regex]::Escape("$url/index.html#reset=") + '([A-Za-z0-9_-]{43})'
    for ($i = 0; $i -lt 50; $i++) {
        $log = Get-Content -LiteralPath "$LogDir\jar.out" -Raw -Encoding UTF8
        if ($log -match $link) { break }
        Start-Sleep -Milliseconds 100
    }
    if ($log -notmatch $link) { throw 'Missing demo reset link' }
    $user.password = [guid]::NewGuid().ToString('N')+'By2'
    $null = Invoke-IdentityRequest 'password/reset' @{token=$Matches[1];password=$user.password}
    $token = (Invoke-IdentityRequest 'login' $user).accessToken
    $profile = Invoke-RestMethod -Uri "$url/api/v1/profile/me" -Headers @{Authorization="Bearer $token"} -TimeoutSec 10
    if (!$id -or $profile.memberId -ne $id) { throw 'Wrong profile' }
    Write-Output 'PASS packaged JAR, demo password reset link, login and profile'
    if ($WithBrowser) {
        & node "$project\frontend\verify.cjs" $url
        if ($LASTEXITCODE) { throw 'Frontend checks failed' }
    }
} finally {
    if ($server -and !$server.HasExited) {
        $server.Kill()
        $server.WaitForExit()
    }
}
