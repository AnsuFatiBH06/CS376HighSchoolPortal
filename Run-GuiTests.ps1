# CS376 HSPS: real Swing tests over the existing university SSH tunnel.
param([ValidateRange(0,2000)][int]$StepDelayMs = 300)
$ErrorActionPreference = 'Stop'
$keys = @('DB_HOST','DB_PORT','DB_NAME','DB_USER','DB_PASSWORD','HSPS_GUI_TESTS','HSPS_GUI_SHARED_DB_ACK','HSPS_GUI_STEP_DELAY_MS')
$saved = @{}
foreach ($key in $keys) { $saved[$key] = [Environment]::GetEnvironmentVariable($key,'Process') }
Push-Location $PSScriptRoot
try {
    if (!(Test-Path 'pom.xml') -or !(Test-Path '.env')) { throw 'Run from the HSPS project root with your existing .env.' }
    if (!(Test-NetConnection 127.0.0.1 -Port 3307 -InformationLevel Quiet)) { throw 'Start the university SSH tunnel on port 3307 first.' }
    # Never accept an alternate database endpoint; retain the existing password in .env.
    $env:DB_HOST = '127.0.0.1'
    $env:DB_PORT = '3307'
    $env:DB_NAME = 'xbb24198'
    $env:DB_USER = 'xbb24198'
    Remove-Item Env:DB_PASSWORD -ErrorAction SilentlyContinue
    $env:HSPS_GUI_TESTS = '1'
    $env:HSPS_GUI_SHARED_DB_ACK = 'I_ACCEPT_SHARED_DB_WRITES'
    $env:HSPS_GUI_STEP_DELAY_MS = [string]$StepDelayMs
    Write-Host 'Running eight GUI tests against temporary records in the shared MariaDB. Keep SSH open; do not interact with the test windows.'
    mvn clean test '-Dtest=PortalGuiTest' '-Djava.awt.headless=false' '-Duser.language=en' '-Duser.country=US'
    if ($LASTEXITCODE -ne 0) { throw 'GUI tests failed. See target/surefire-reports. If cleanup failed, retain the printed fixture ID for targeted cleanup.' }
    Write-Host 'GUI test command succeeded. Verify eight tests ran with zero skipped, failures or errors.'
} finally {
    foreach ($key in $keys) { [Environment]::SetEnvironmentVariable($key,$saved[$key],'Process') }
    Pop-Location
}
