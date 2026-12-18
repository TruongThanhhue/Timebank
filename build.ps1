param([switch]$Offline, [switch]$IdentityTests)
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\tools\project-env.ps1"
Push-Location -LiteralPath $project
try {
    $mvn = (Get-Command mvn.cmd -ErrorAction SilentlyContinue).Source
    if (!$mvn) {
        $mvn = Get-ChildItem -Path 'C:\Program Files\JetBrains\*\plugins\maven\lib\maven3\bin\mvn.cmd' -File -ErrorAction SilentlyContinue |
            Sort-Object FullName -Descending | Select-Object -First 1 -ExpandProperty FullName
    }
    if (!$mvn) { throw 'Maven 3.9 required' }
    $options = @('-B', '-ntp', "-Dmaven.repo.local=$project\.maven-repo")
    if ($Offline) { $options += '-o' }
    if ($IdentityTests) { $options += @('-Dtimebank.test.identity=true','-Dtimebank.test.postgres=true') }
    & $mvn @options verify
    if ($LASTEXITCODE) { throw 'TimeBank build failed' }
} finally {
    Pop-Location
}
