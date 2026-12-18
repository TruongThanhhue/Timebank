# Rebuild vendor CSS, fonts and scripts after changing the UI. Run in a separate PowerShell process.
param([switch]$Offline)
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\project-env.ps1"
$env:npm_config_cache = "$run\npm-cache"
$env:npm_config_userconfig = "$run\home\.npmrc"
$env:npm_config_update_notifier = 'false'
$env:BROWSERSLIST_IGNORE_OLD_DATA = 'true'
$env:NODE_COMPILE_CACHE = "$run\node-cache"
Push-Location -LiteralPath "$project\frontend"
try {
    $options = @('install','--ignore-scripts','--no-fund','--no-audit')
    if ($Offline) { $options += '--offline' }
    & npm.cmd @options
    if ($LASTEXITCODE) { throw 'Could not install frontend dependencies' }
    & node build.cjs
    if ($LASTEXITCODE) { throw 'Could not generate frontend assets' }
} finally {
    Pop-Location
}
