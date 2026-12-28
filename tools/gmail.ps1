# Saves the Gmail sender into config/mail.properties (ignored by Git) after one test email has gone through.
$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $PSScriptRoot
Write-Host 'Can mat khau ung dung 16 chu, khong phai mat khau dang nhap Gmail.'
Write-Host 'Bat xac minh 2 buoc roi tao tai https://myaccount.google.com/apppasswords'
$user = (Read-Host 'Dia chi Gmail gui thu').Trim()
$password = (Read-Host 'Mat khau ung dung') -replace '\s'
if ($user -notmatch '^[a-z0-9.]+@gmail\.com$') { Write-Host 'Dia chi Gmail khong dung.'; exit 1 }
if ($password -notmatch '^[a-z]{16}$') { Write-Host 'Mat khau ung dung phai du 16 chu cai.'; exit 1 }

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
$null = New-Item -ItemType Directory -Force -Path "$project\config"
[IO.File]::WriteAllText("$project\config\mail.properties", "GMAIL_USER=$user`nGMAIL_APP_PASSWORD=$password`n")
Write-Host 'Xong. Da luu vao config\mail.properties.'
Write-Host 'Dung ban demo, chay build.ps1 mot lan (neu vua keo code moi) roi mo lai demo de gui thu that.'
