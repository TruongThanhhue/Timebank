# Run the same Maven action as NetBeans F6, from a stand-alone terminal.
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath (Split-Path -Parent $PSScriptRoot)
if (Test-Path 'C:\Program Files\Java\jdk-21\bin\java.exe') {
    $env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'
    $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
}
$mvn = (Get-Command mvn.cmd -ErrorAction SilentlyContinue).Source
if (!$mvn) {
    $mvn = Get-ChildItem -Path 'C:\Program Files\JetBrains\*\plugins\maven\lib\maven3\bin\mvn.cmd','C:\Program Files\NetBeans-*\netbeans\java\maven\bin\mvn.cmd' -File -ErrorAction SilentlyContinue |
        Sort-Object FullName -Descending | Select-Object -First 1 -ExpandProperty FullName
}
if (!$mvn) {throw 'Maven unavailable. Open this project in NetBeans 29 and press F6.'}
[xml]$settings = Get-Content -LiteralPath nbactions.xml -Raw -Encoding UTF8
$run = $settings.actions.action | Where-Object { $_.actionName -eq 'run' }
$arguments = @('-B','-ntp') + @($run.goals.goal)
foreach ($prop in $run.properties.ChildNodes) { $arguments += "-D$($prop.Name)=$($prop.InnerText)" }
& $mvn @arguments
exit $LASTEXITCODE
