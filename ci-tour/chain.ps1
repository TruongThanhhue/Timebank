$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [Text.Encoding]::UTF8
function Say($t) { Write-Host ("{0:HH:mm:ss} {1}" -f (Get-Date), $t) }
$here = (Get-Location).Path; $web = 'E:\Timebank\TimeBank'
if (!(Test-Path 'E:\')) { $null = New-Item -ItemType Directory -Force C:\oe; subst E: C:\oe }
$null = New-Item -ItemType Directory -Force $web
git archive --format=zip -o "$env:RUNNER_TEMP\web.zip" bf6e372; Expand-Archive "$env:RUNNER_TEMP\web.zip" $web -Force
Say 'dựng JAR máy chủ cũ'
powershell -NoProfile -ExecutionPolicy RemoteSigned -File "$web\build.ps1" > old-build.log; Say "build cũ: $LASTEXITCODE"
Get-FileHash "$web\target\timebank.jar" | ForEach-Object { Say "JAR cũ $($_.Hash.Substring(0,12))" }
function Start-Web($log) {
    $p = Start-Process powershell -PassThru -WindowStyle Hidden -ArgumentList '-NoProfile','-ExecutionPolicy','RemoteSigned','-File',"$web\tools\identity.ps1",'-DemoF10','-Port','8081','-PgBin',"`"$env:PGBIN`"" -RedirectStandardOutput "$here\$log" -RedirectStandardError "$here\$log.err"
    foreach ($i in 1..120) { try { $null = Invoke-WebRequest -UseBasicParsing 'http://127.0.0.1:8081/api/v1/skills'; Say "$log sẵn sàng"; return } catch { Start-Sleep 1 } }
    Get-Content "$here\$log","$here\$log.err" | Select-Object -Last 30; throw 'máy chủ không lên'
}
mvn.cmd -q compile org.apache.maven.plugins:maven-dependency-plugin:3.8.1:build-classpath "-Dmdep.outputFile=cp.txt"
$w = (Get-Item .).PSDrive.Root + 'tmp\w'; $null = New-Item -ItemType Directory -Force "$w\shots","$w\out"
$env:CLASSPATH = "target\classes;$w\out;" + (Get-Content cp.txt -Raw).Trim()
javac -nowarn -encoding UTF-8 -d "$w\out" (Get-ChildItem ci-tour\*.java | ForEach-Object FullName)
$o = '-Dstdout.encoding=UTF-8','-Dstderr.encoding=UTF-8','-Dserver=http://127.0.0.1:8081'
function Tour($class, $more, $log) { $p = Start-Process java -PassThru -NoNewWindow -ArgumentList ($o + $more + $class) -RedirectStandardOutput $log -RedirectStandardError "$log.err"; if (!$p.WaitForExit(150000)) { $p.Kill(); Say "$class quá giờ" }
    Get-Content $log -Encoding UTF8 | ForEach-Object { $_.Substring(0, [Math]::Min(230, $_.Length)) }; Get-Content "$log.err" -Encoding UTF8 | Select-Object -First 8 }
Start-Web 'web-old.log'
Say 'form mới, máy chủ cũ'; Tour 'K' @() 'K1.log'
Say 'chạy Cai_Tro_Ly.cmd'
$c = Start-Process cmd -PassThru -WorkingDirectory C:\ -ArgumentList "/c `"`"$here\Cai_Tro_Ly.cmd`" > `"$here\install.log`" 2>&1`""
$null = $c.Handle; Start-Sleep 5
powershell -NoProfile -ExecutionPolicy Bypass -File ci-tour\keys.ps1 -Id $c.Id -Text 'sk-or-thu-khong-co-that'; Say "phím: $(Get-Content ci-tour\keys.log)"
foreach ($i in 1..90) { Start-Sleep 5; if ($c.HasExited) { break }; if ((Get-Content install.log -Raw) -match 'Press any key|installed|not|failed|starts with') { powershell -NoProfile -ExecutionPolicy Bypass -File ci-tour\keys.ps1 -Id $c.Id -Text '' } }
Say "xong: $($c.HasExited)"; Get-Content install.log | Select-String 'OpenRouter|Tests run:.*Skipped: \d+$|BUILD|installed|ERROR|At |throw|Press' | ForEach-Object Line | Select-Object -Last 14
Get-FileHash "$web\target\timebank.jar" | ForEach-Object { Say "JAR mới $($_.Hash.Substring(0,12))" }
Say "khóa: $(Get-Content "$web\config\openrouter.properties")"
foreach ($f in 'src\main\java\vn\edu\timebank\assistant','src\test\java\vn\edu\timebank\assistant','src\test\resources\assistant') { $a = Get-ChildItem -Recurse -File $f | Get-FileHash; $b = Get-ChildItem -Recurse -File "$web\$f" | Get-FileHash; Say "$f khớp: $(!(Compare-Object $a.Hash $b.Hash))" }
Say "cổng 8081 đã tắt: $(!(Get-NetTCPConnection -LocalPort 8081 -State Listen -ErrorAction SilentlyContinue))"
Start-Sleep 5; Start-Web 'web-new.log'
Get-Content web-new.log | Select-String 'OpenRouterAi' | ForEach-Object Line
Say 'form mới, máy chủ mới'; Tour 'K' @() 'K2.log'; Tour 'J' @('-Dname=wj','-Dwho=an@demo.test','-Dk=1') 'J.log'
java '-Dstdout.encoding=UTF-8' Sheet 'wj1,wj2,wj3' 'wj4,wj5,wj7'
exit 0
