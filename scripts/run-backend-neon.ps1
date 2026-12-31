$ErrorActionPreference = 'Stop'

# Parses Neon DATABASE_URL (pooled) and DATABASE_URL_UNPOOLED (direct) from .env.local
# into Spring Boot JDBC env vars WITHOUT printing secrets.
$root = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $root '.env.local'
if (-not (Test-Path $envFile)) {
    throw ".env.local not found. Run 'neon deploy' first."
}

$vars = @{}
foreach ($line in Get-Content $envFile) {
    if ($line -match '^\s*([A-Za-z_][A-Za-z0-9_]*)=(.*)$') {
        $k = $matches[1]
        $v = $matches[2].Trim().Trim('"').Trim("'")
        $vars[$k] = $v
    }
}

function Convert-NeonUrlToJdbc([string]$pgUrl, [bool]$pooled) {
    $uri = [System.Uri]$pgUrl
    $userInfo = $uri.UserInfo.Split(':', 2)
    $user = [System.Uri]::UnescapeDataString($userInfo[0])
    $pass = if ($userInfo.Length -gt 1) { [System.Uri]::UnescapeDataString($userInfo[1]) } else { '' }
    $db = $uri.AbsolutePath.TrimStart('/')
    $jdbc = "jdbc:postgresql://$($uri.Host)/$db`?sslmode=require"
    if ($pooled) {
        # Required for PgBouncer transaction-mode pooling with PostgreSQL JDBC driver
        $jdbc = "$jdbc&prepareThreshold=0"
    }
    return @{ Url = $jdbc; User = $user; Password = $pass }
}

if (-not $vars.ContainsKey('DATABASE_URL')) {
    throw "DATABASE_URL missing in .env.local"
}

$pooled = Convert-NeonUrlToJdbc $vars['DATABASE_URL'] $true
$direct = if ($vars.ContainsKey('DATABASE_URL_UNPOOLED')) {
    Convert-NeonUrlToJdbc $vars['DATABASE_URL_UNPOOLED'] $false
} else {
    $pooled
}

$env:SPRING_DATASOURCE_URL = $pooled.Url
$env:SPRING_DATASOURCE_USERNAME = $pooled.User
$env:SPRING_DATASOURCE_PASSWORD = $pooled.Password
$env:SPRING_FLYWAY_URL = $direct.Url
$env:SPRING_FLYWAY_USERNAME = $direct.User
$env:SPRING_FLYWAY_PASSWORD = $direct.Password

Write-Host "Loaded Neon JDBC config (pooled app endpoint + direct migration endpoint)."
Write-Host "Starting Spring Boot backend against Neon branch '$($vars['NEON_BRANCH'])'..."

Set-Location $root
& (Join-Path $root 'backend\mvnw.cmd') -f (Join-Path $root 'backend\pom.xml') spring-boot:run '-Dspring-boot.run.profiles=prod'
