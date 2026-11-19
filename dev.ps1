# Starts everything on Windows: database + login server + PDF converter (Docker), the Spring Boot API and
# the React app. Run in PowerShell from this folder:  powershell -ExecutionPolicy Bypass -File .\dev.ps1
$ErrorActionPreference = 'Stop'
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
$EnvFile = Join-Path $Root '.env'
$Compose = Join-Path $Root 'docker-compose.yml'

# Runs a program quietly and returns whether it succeeded (exit code 0). Windows PowerShell 5.1
# turns a program's stderr text into a terminating error when output is redirected and
# $ErrorActionPreference is 'Stop', so it is relaxed here just for the call.
function Test-Command([scriptblock]$Command) {
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        & $Command *> $null
        return ($LASTEXITCODE -eq 0)
    } finally {
        $ErrorActionPreference = $previous
    }
}

# First run: create .env from the example with a fresh random secret.
if (-not (Test-Path $EnvFile)) {
    $chars = [char[]]'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789'
    $secret = -join (1..40 | ForEach-Object { $chars | Get-Random })
    $lines = (Get-Content (Join-Path $Root '.env.example')) -replace '^KEYCLOAK_ADMIN_CLIENT_SECRET=.*', "KEYCLOAK_ADMIN_CLIENT_SECRET=$secret"
    # UTF-8 without a BOM: Windows PowerShell's "UTF8" adds one, which hides the first setting.
    [System.IO.File]::WriteAllLines($EnvFile, [string[]]$lines, (New-Object System.Text.UTF8Encoding $false))
    Write-Host 'Created .env with a new secret.'
}

# Keycloak's database password: added to older .env files too (empty or missing).
$envLines = [System.IO.File]::ReadAllLines($EnvFile)
if (-not ($envLines | Where-Object { $_ -match '^KC_DB_PASSWORD=.+' })) {
    $kcPass = -join (1..32 | ForEach-Object { $chars = [char[]]'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789'; $chars | Get-Random })
    $kept = @($envLines | Where-Object { $_ -notmatch '^KC_DB_PASSWORD=' })
    $kept += '', '# Keycloak database password (generated)', "KC_DB_PASSWORD=$kcPass"
    [System.IO.File]::WriteAllLines($EnvFile, [string[]]$kept, (New-Object System.Text.UTF8Encoding $false))
    Write-Host 'Added KC_DB_PASSWORD to .env.'
}

# Load .env into this session (the API and web app windows inherit it).
Get-Content $EnvFile | ForEach-Object { $_.TrimStart([char]0xFEFF) } | Where-Object { $_ -match '^\s*[A-Za-z_][A-Za-z0-9_]*=' } | ForEach-Object {
    $name, $value = $_ -split '=', 2
    [Environment]::SetEnvironmentVariable($name.Trim(), $value.Trim(), 'Process')
}

# Find Claude Code: PATH (claude.exe), the native installer, then the newest VS Code extension.
if (-not $env:CLAUDE_CLI_PATH) {
    $cmd = Get-Command claude.exe -ErrorAction SilentlyContinue
    if ($cmd) { $env:CLAUDE_CLI_PATH = $cmd.Source }
}
if (-not $env:CLAUDE_CLI_PATH) {
    $native = Join-Path $env:USERPROFILE '.local\bin\claude.exe'
    if (Test-Path $native) { $env:CLAUDE_CLI_PATH = $native }
}
if (-not $env:CLAUDE_CLI_PATH) {
    $ext = Get-ChildItem (Join-Path $env:USERPROFILE '.vscode\extensions') -Directory -Filter 'anthropic.claude-code-*' -ErrorAction SilentlyContinue |
        Sort-Object Name -Descending |
        ForEach-Object { Join-Path $_.FullName 'resources\native-binary\claude.exe' } |
        Where-Object { Test-Path $_ } | Select-Object -First 1
    if ($ext) { $env:CLAUDE_CLI_PATH = $ext }
}
if ((-not $env:AI_PROVIDER -or $env:AI_PROVIDER -eq 'claude-cli') -and -not $env:CLAUDE_CLI_PATH) {
    Write-Error 'Claude Code not found. Install it (https://claude.com/claude-code) and sign in, or set CLAUDE_CLI_PATH in .env.'
}
Write-Host "Claude Code: $env:CLAUDE_CLI_PATH"

foreach ($tool in 'java', 'node', 'npm', 'docker') {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) {
        Write-Error "$tool was not found. Install it (see SETUP.md), then close and reopen PowerShell."
    }
}
if (-not (Test-Command { docker info })) { Write-Error 'Docker is not running. Open Docker Desktop, wait until it says running, then try again.' }

Write-Host 'Starting the database, login server and PDF converter (Docker)...'
docker compose -f $Compose up -d --build
if ($LASTEXITCODE -ne 0) { Write-Error 'docker compose could not start the services (see the messages above).' }

Write-Host 'Waiting for the database...'
$dbUser = if ($env:DB_USER) { $env:DB_USER } else { 'sopgen' }
for ($i = 0; $i -lt 30; $i++) {
    if (Test-Command { docker compose -f $Compose exec -T postgres pg_isready -U $dbUser }) { break }
    Start-Sleep -Seconds 2
}

Write-Host 'Waiting for the login server...'
for ($i = 0; $i -lt 60; $i++) {
    try {
        Invoke-WebRequest -UseBasicParsing 'http://localhost:8180/realms/sop-generator/.well-known/openid-configuration' | Out-Null
        break
    } catch { Start-Sleep -Seconds 3 }
}

$frontend = Join-Path $Root 'frontend'
if (-not (Test-Path (Join-Path $frontend 'node_modules'))) {
    Write-Host 'Installing web app packages (first run only)...'
    Push-Location $frontend; npm.cmd install --no-fund --no-audit; Pop-Location
}

Write-Host 'Starting API on http://localhost:8090 and web app on http://localhost:5173 (two new windows)...'
# npm.cmd (not npm.ps1) and -ExecutionPolicy Bypass: the new windows must not be blocked by script policy.
Start-Process powershell -ArgumentList '-NoExit', '-ExecutionPolicy', 'Bypass', '-Command', "Set-Location '$Root\backend'; .\mvnw.cmd spring-boot:run"
Start-Process powershell -ArgumentList '-NoExit', '-ExecutionPolicy', 'Bypass', '-Command', "Set-Location '$frontend'; npm.cmd run dev"
Write-Host 'When both windows are ready, open http://localhost:5173'
