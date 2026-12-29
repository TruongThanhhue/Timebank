# Saves the Gmail sender into config/mail.properties (ignored by Git) after one test email has gone through.
# The server sends the emails, so the web project gets the same file when Swing connects to it.
$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $PSScriptRoot
Write-Host 'Can mat khau ung dung 16 chu, khong phai mat khau dang nhap Gmail.'
Write-Host 'Bat xac minh 2 buoc roi tao tai https://myaccount.google.com/apppasswords'
$user = (Read-Host 'Dia chi Gmail gui thu').Trim()
$password = (Read-Host 'Mat khau ung dung') -replace '\s'
if ($user -notmatch '^[a-z0-9.]+@gmail\.com$') { Write-Host 'Dia chi Gmail khong dung.'; exit 1 }
if ($password -notmatch '^[a-z]{16}$') { Write-Host 'Mat khau ung dung phai du 16 chu cai.'; exit 1 }
$projects = @($project)
Write-Host 'Swing dang dung chung may chu voi ban web thi nhap thu muc du an web (noi co Run_TimeBank.cmd).'
$web = (Read-Host 'Thu muc du an web, khong co thi bam Enter').Trim(' "')
if ($web) {
    if (!(Test-Path -LiteralPath "$web\src\main\resources")) { Write-Host 'Khong phai thu muc du an TimeBank.'; exit 1 }
    $projects += $web
}

Write-Host "Dang gui thu thu toi $user ..."
[Net.ServicePointManager]::SecurityProtocol = 'Tls12'
$smtp = [Net.Mail.SmtpClient]::new('smtp.gmail.com', 587)
$smtp.EnableSsl = $true
$smtp.Timeout = 15000
$smtp.Credentials = [Net.NetworkCredential]::new($user, $password)
try {
    $smtp.Send($user, $user, 'TimeBank - Thu nghiem', 'Gmail da noi voi TimeBank.')
} catch {
    Write-Host "Khong gui duoc, chua luu gi: $($_.Exception.GetBaseException().Message)"
    exit 1
}
foreach ($folder in $projects) {
    $null = New-Item -ItemType Directory -Force -Path "$folder\config"
    [IO.File]::WriteAllText("$folder\config\mail.properties", "GMAIL_USER=$user`nGMAIL_APP_PASSWORD=$password`n")
    Write-Host "Da luu vao $folder\config\mail.properties"
}
Write-Host 'Xong. Tat may chu TimeBank roi mo lai de gui thu that.'
