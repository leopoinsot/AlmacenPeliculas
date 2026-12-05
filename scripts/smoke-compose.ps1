$ErrorActionPreference = 'Stop'

$services = @(
    'rabbitmq',
    'mongodb',
    'mailpit',
    'keycloak',
    'catalogo-service',
    'carrito-service',
    'compras-service',
    'usuarios-service',
    'descuentos-service',
    'ratings-service',
    'notificaciones-service',
    'gateway',
    'frontend'
)

foreach ($service in $services) {
    $containerId = (& docker compose ps -q $service).Trim()
    if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($containerId)) {
        throw "El contenedor '$service' no está creado. Ejecutá docker compose up -d --build."
    }

    $health = (& docker inspect --format='{{.State.Health.Status}}' $containerId).Trim()
    if ($LASTEXITCODE -ne 0 -or $health -ne 'healthy') {
        throw "El contenedor '$service' no está healthy (estado: $health)."
    }
    Write-Output "healthy $service"
}

$checks = @(
    'http://localhost:8080/actuator/health',
    'http://localhost:8080/peliculas?page=0',
    'http://localhost:9090/realms/almacen-peliculas/.well-known/openid-configuration',
    'http://localhost:5173/',
    'http://localhost:8025/'
)

foreach ($uri in $checks) {
    $response = Invoke-WebRequest -UseBasicParsing -Uri $uri
    if ($response.StatusCode -ne 200) {
        throw "Smoke check falló: $uri respondió $($response.StatusCode)."
    }
    Write-Output "HTTP 200 $uri"
}

if (-not [string]::IsNullOrWhiteSpace($env:SMOKE_BEARER_TOKEN)) {
    $headers = @{ Authorization = "Bearer $env:SMOKE_BEARER_TOKEN" }
    $protectedChecks = @(
        'http://localhost:8080/carrito',
        'http://localhost:8080/compras',
        'http://localhost:8080/usuarios/me',
        'http://localhost:8080/descuentos/vigentes?peliculaIds=1',
        'http://localhost:8080/ratings/peliculas/1'
    )
    foreach ($uri in $protectedChecks) {
        $response = Invoke-WebRequest -UseBasicParsing -Uri $uri -Headers $headers
        if ($response.StatusCode -ne 200) {
            throw "Smoke check protegido falló: $uri respondió $($response.StatusCode)."
        }
        Write-Output "HTTP 200 autenticado $uri"
    }
}
