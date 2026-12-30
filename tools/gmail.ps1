# One sender for the local web server and Swing. No messages sent by this setup.
param([string]$Sender, [switch]$Check)
$ErrorActionPreference = 'Stop'
if (!$Sender -and !$Check) { $Sender = (Read-Host 'Gmail address that sends the codes').Trim() }
$store = Join-Path $env:LOCALAPPDATA 'TimeBank\mail'
$dest = Join-Path $store 'sender.xml'
if ($Check) {
    $saved = Import-Clixml -LiteralPath $dest
    $Sender = $saved.UserName
    $password = $saved.GetNetworkCredential().Password
} else {
    $secret = Read-Host "Gmail app password for $Sender" -AsSecureString
    $password = ([Net.NetworkCredential]::new('', $secret)).Password -replace '\s',''
}
if ($Sender -notmatch '^[a-z0-9.]+@gmail\.com$' -or $password -notmatch '^[a-z]{16}$') {
    throw 'Check the Gmail address and the 16-letter app password.'
}
try {
    # Send the curl option on stdin. The password never appears in process arguments.
    $option = 'user = "' + $Sender + ':' + $password + '"'
    $option | & "$env:SystemRoot\System32\curl.exe" -q --config - --silent --ssl-reqd --noproxy '*' --connect-timeout 10 --max-time 22 --request NOOP --output NUL --url 'smtp://smtp.gmail.com:587'
    $status = $LASTEXITCODE
    if ($status -eq 67) { throw 'Gmail declined authentication. Check the address and generate a fresh app password.' }
    if ($status) { throw "Could not verify Gmail over TLS (curl $status). No files changed." }
    if (!$Check) {
        $null = New-Item -ItemType Directory -Force -Path $store
        $safe = ConvertTo-SecureString $password -AsPlainText -Force
        $credential = [Management.Automation.PSCredential]::new($Sender, $safe)
        $tmp = Join-Path $store ('sender-' + [guid]::NewGuid().ToString('N') + '.xml')
        $credential | Export-Clixml -LiteralPath $tmp
        Move-Item -LiteralPath $tmp -Destination $dest -Force
        Write-Host 'Saved a Windows DPAPI-protected credential. Restart the local TimeBank server to apply.'
    }
    Write-Host "SMTP authentication OK for $Sender. No email sent."
} finally {
    $password = $option = $null
}
