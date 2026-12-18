# Source this helper from a new PowerShell process. No persistent OS changes.
$project = Split-Path -Parent $PSScriptRoot
$run = Join-Path $project '.runtime'
$null = New-Item -ItemType Directory -Force -Path "$run\tmp","$run\home","$run\home\AppData\Roaming","$run\home\AppData\Local"
$env:TEMP = $env:TMP = $env:TMPDIR = "$run\tmp"
$env:USERPROFILE = $env:HOME = "$run\home"
$env:APPDATA = "$run\home\AppData\Roaming"
$env:LOCALAPPDATA = "$run\home\AppData\Local"
$env:PSModuleAnalysisCachePath = "$run\tmp\PSModuleAnalysisCache"
$env:JAVA_TOOL_OPTIONS = "-XX:-UsePerfData -Dfile.encoding=UTF-8 ""-Djava.io.tmpdir=$run\tmp"" ""-Duser.home=$run\home"""
$env:MAVEN_SKIP_RC = '1'
if (Test-Path -LiteralPath 'C:\Program Files\Java\jdk-21\bin\java.exe') {
    $env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'
}
