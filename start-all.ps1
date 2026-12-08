param(
    [ValidateRange(10, 1800)]
    [int]$StartupTimeoutSeconds = 180
)

$ErrorActionPreference = 'Stop'
$services = [ordered]@{
    'usuario-service' = 9091
    'admin-service' = 9092
    'colaborador-service' = 9093
    'webpay-service' = 9094
    'product-service' = 9095
    'historial-service' = 9096
    'api-gateway' = 9090
}

function Test-ServiceHealth([int]$Port) {
    try {
        $health = Invoke-RestMethod "http://127.0.0.1:$Port/actuator/health" -TimeoutSec 2
        return $health.status -eq 'UP'
    } catch {
        return $false
    }
}

function Test-TcpPort([string]$Computer, [int]$Port) {
    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $connection = $client.ConnectAsync($Computer, $Port)
        return $connection.Wait(1500) -and $client.Connected
    } catch {
        return $false
    } finally {
        $client.Dispose()
    }
}

$dbHost = if ($env:DB_HOST) { $env:DB_HOST } else { '127.0.0.1' }
$dbPort = if ($env:DB_PORT) { [int]$env:DB_PORT } else { 3306 }
if (-not (Test-TcpPort $dbHost $dbPort)) {
    throw "MySQL no responde en ${dbHost}:$dbPort. Inicia MySQL en XAMPP o revisa DB_HOST y DB_PORT."
}

if (-not $env:MAIL_USERNAME -or -not $env:MAIL_PASSWORD) {
    Write-Warning 'SMTP sin credenciales en esta sesion. Configura MAIL_USERNAME y MAIL_PASSWORD si vas a probar el correo.'
}

$logDirectory = Join-Path $PSScriptRoot 'target\start-all'
New-Item -ItemType Directory -Force -Path $logDirectory | Out-Null
$pending = @{}
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss-fff'

foreach ($service in $services.Keys) {
    $port = $services[$service]
    if (Test-ServiceHealth $port) {
        Write-Host "$service ($port): UP, ya estaba activo."
        continue
    }

    $process = $null
    if (-not (Test-TcpPort '127.0.0.1' $port)) {
        $outputLog = Join-Path $logDirectory "$stamp-$service.log"
        $errorLog = Join-Path $logDirectory "$stamp-$service-error.log"
        $process = Start-Process -FilePath $env:ComSpec -ArgumentList '/d', '/c', 'mvnw.cmd -B -ntp spring-boot:run -DskipTests' `
            -WorkingDirectory (Join-Path $PSScriptRoot $service) -WindowStyle Hidden `
            -RedirectStandardOutput $outputLog -RedirectStandardError $errorLog -PassThru
        Write-Host "$service ($port): iniciando."
    } else {
        Write-Host "$service ($port): esperando al proceso que ya ocupa el puerto."
    }
    $pending[$service] = $process
}

$failed = @()
$deadline = (Get-Date).AddSeconds($StartupTimeoutSeconds)
while ($pending.Count -gt 0 -and (Get-Date) -lt $deadline) {
    foreach ($service in @($pending.Keys)) {
        $port = $services[$service]
        $process = $pending[$service]
        if (Test-ServiceHealth $port) {
            Write-Host "$service ($port): UP."
            $pending.Remove($service)
        } elseif ($null -ne $process -and $process.HasExited) {
            $failed += "$service ($port)"
            $pending.Remove($service)
        }
    }
    if ($pending.Count -gt 0) { Start-Sleep -Seconds 2 }
}

$failed += @($pending.Keys | ForEach-Object { "$_ ($($services[$_]))" })
if ($failed.Count -gt 0) {
    Write-Error "Servicios sin estado UP: $($failed -join ', '). Revisa los registros en $logDirectory."
    exit 1
}

Write-Host 'Los siete servicios estan UP. Gateway: http://127.0.0.1:9090/actuator/health'
