$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $root '.env.local'
if (-not (Test-Path $envFile)) {
    throw ".env.local not found."
}

$vars = @{}
foreach ($line in Get-Content $envFile) {
    if ($line -match '^\s*([A-Za-z_][A-Za-z0-9_]*)=(.*)$') {
        $vars[$matches[1]] = $matches[2].Trim().Trim('"').Trim("'")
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
        $jdbc = "$jdbc&prepareThreshold=0"
    }
    return @{ Url = $jdbc; User = $user; Password = $pass; Host = $uri.Host; Db = $db }
}

$pooled = Convert-NeonUrlToJdbc $vars['DATABASE_URL'] $true
$direct = Convert-NeonUrlToJdbc $vars['DATABASE_URL_UNPOOLED'] $false

Write-Host "Neon branch:      $($vars['NEON_BRANCH']) ($($vars['NEON_BRANCH_ID']))"
Write-Host "Pooled host:      $($pooled.Host) (db=$($pooled.Db), prepareThreshold=0)"
Write-Host "Direct host:      $($direct.Host) (db=$($direct.Db), for Flyway)"

$env:SPRING_DATASOURCE_URL = $pooled.Url
$env:SPRING_DATASOURCE_USERNAME = $pooled.User
$env:SPRING_DATASOURCE_PASSWORD = $pooled.Password
$env:SPRING_FLYWAY_URL = $direct.Url
$env:SPRING_FLYWAY_USERNAME = $direct.User
$env:SPRING_FLYWAY_PASSWORD = $direct.Password
$env:ORBIT_COOKIE_SECURE = 'false'
$env:PORT = '8081'

$logOut = Join-Path $root 'backend\target\neon-verify.log'
$logErr = Join-Path $root 'backend\target\neon-verify.err.log'
$proc = Start-Process -FilePath 'cmd.exe' `
    -ArgumentList '/c', 'backend\mvnw.cmd -f backend\pom.xml spring-boot:run -Dspring-boot.run.profiles=prod' `
    -WorkingDirectory $root -PassThru -NoNewWindow `
    -RedirectStandardOutput $logOut -RedirectStandardError $logErr

try {
    $ok = $false
    for ($i = 0; $i -lt 90; $i++) {
        Start-Sleep -Seconds 2
        if ($proc.HasExited) {
            Get-Content $logOut -Tail 40 -ErrorAction SilentlyContinue
            Get-Content $logErr -Tail 40 -ErrorAction SilentlyContinue
            throw "Spring Boot exited early with code $($proc.ExitCode)"
        }
        try {
            $resp = Invoke-WebRequest -UseBasicParsing -TimeoutSec 2 http://localhost:8081/actuator/health
            if ($resp.StatusCode -eq 200) {
                Write-Host "HEALTH_CHECK:     $($resp.Content)"
                $ok = $true
                break
            }
        } catch {}
    }
    if (-not $ok) {
        Get-Content $logOut -Tail 40 -ErrorAction SilentlyContinue
        throw "Backend did not become healthy in time."
    }

    # Print Flyway migration summary line(s)
    Select-String -Path $logOut -Pattern 'Successfully applied|Schema .* is up to date|Current version of schema|HikariPool-1 - Start completed' |
        ForEach-Object { Write-Host "LOG: $($_.Line.Trim())" }

    # Smoke-test auth register -> profile -> delete against live Neon PostgreSQL
    $email = "neon_verify_$([guid]::NewGuid().ToString('N').Substring(0,8))@orbit.local"
    $regBody = @{ fullName = 'Neon Verify'; email = $email; password = 'StrongPassword123!' } | ConvertTo-Json
    $reg = Invoke-RestMethod -Method Post -Uri 'http://localhost:8081/api/v1/auth/register' -ContentType 'application/json' -Body $regBody
    Write-Host "AUTH_REGISTER:    OK (userId=$($reg.user.id), email=$($reg.user.email))"

    $profile = Invoke-RestMethod -Method Get -Uri 'http://localhost:8081/api/v1/users/profile' -Headers @{ Authorization = "Bearer $($reg.accessToken)" }
    Write-Host "PROFILE_READ:     OK (timezone=$($profile.preferences.timezone), modules=$($profile.modules.Count))"

    $areas = Invoke-RestMethod -Method Get -Uri 'http://localhost:8081/api/v1/life-areas' -Headers @{ Authorization = "Bearer $($reg.accessToken)" }
    Write-Host "LIFE_AREAS_SEED:  OK (count=$($areas.Count))"

    Invoke-RestMethod -Method Delete -Uri 'http://localhost:8081/api/v1/users/account' -Headers @{ Authorization = "Bearer $($reg.accessToken)" } | Out-Null
    Write-Host "CLEANUP:          OK (test account soft-deleted)"
} finally {
    if ($proc -and -not $proc.HasExited) {
        taskkill /PID $proc.Id /T /F | Out-Null
    }
    Write-Host "SERVER_STOPPED:   OK (port 8081)"
}
