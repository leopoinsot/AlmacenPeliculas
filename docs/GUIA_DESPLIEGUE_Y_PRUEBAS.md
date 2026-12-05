# Despliegue local y pruebas integrales

## Requisitos

- Docker Desktop con Docker Compose v2.
- Acceso a los registros de imágenes públicos y Maven/npm para construir las imágenes.
- Puertos locales libres: 5173, 8080, 9090, 1025, 27017, 5672, 8025 y 15672.

Las credenciales del archivo `.env.example` son exclusivamente de desarrollo local y Compose publica los puertos en loopback. No reutilizarlas fuera de una máquina de desarrollo.

## Arranque

Desde la raíz del repositorio, en PowerShell:

```powershell
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
docker compose config --quiet
docker compose up -d --build --wait --wait-timeout 360
docker compose ps
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\smoke-compose.ps1
```

La construcción compila el monolito/gateway, los siete servicios y la SPA. El gateway está en `http://localhost:8080`, la SPA en `http://localhost:5173`, Keycloak en `http://localhost:9090`, la consola RabbitMQ en `http://localhost:15672` y Mailpit en `http://localhost:8025`. Las credenciales de administración local son `admin` / `admin-local-only` para Keycloak y `almacen` / `almacen-local-only` para RabbitMQ, según el `.env.example`.

Compose no publica puertos de los microservicios: las llamadas del navegador pasan por el gateway. Las aplicaciones validan el `iss` público `http://localhost:9090/realms/almacen-peliculas`, pero obtienen las claves JWKS por el nombre interno `keycloak`. MongoDB inicia `rs0` antes de Compras; las bases H2 de cada servicio y los datos del broker/replica set usan volúmenes separados. `docker compose down` conserva los datos; no usar `-v` salvo que se quiera borrar explícitamente el entorno local.

## Usuarios de prueba

El realm importado se conserva sin modificaciones y no incluye usuarios de prueba. En Keycloak Admin Console (`http://localhost:9090/admin`):

1. Iniciá sesión con las credenciales de administración locales indicadas arriba y seleccioná el realm `almacen-peliculas`.
2. Creá el usuario `smoke-cliente`, email `smoke-cliente@example.test`, nombre `Smoke`, apellido `Cliente`, habilitado y con email verificado.
3. En **Credentials**, asigná `Test123!` como contraseña y desactivá **Temporary**. En **Groups**, unilo al grupo existente `clientes`.
4. Creá `smoke-admin` (`smoke-admin@example.test`) con contraseña `Test123!`, email verificado y grupo existente `administradores`.

Son cuentas descartables para el realm de desarrollo. No uses el flujo OAuth de contraseña; iniciá sesión desde la SPA mediante Authorization Code + PKCE.

## Recorrido E2E

1. Iniciá la SPA en `http://localhost:5173` como `smoke-admin`. Desde la gestión de películas, creá una película con precio positivo, stock mayor que cero, género/formato válidos y datos de presentación. Anotá el `idPelicula`. El GET público equivalente es `GET http://localhost:8080/peliculas?page=0`.
2. No hay una pantalla de administración de descuentos en la SPA. Iniciá sesión como `smoke-admin`, obtené el access token de esa sesión (sin usar password grant) y creá una promoción por la API con monto fijo menor al precio:

   ```powershell
   $now = Get-Date
   $discount = @{
       peliculaId = $idPelicula
       fechaInicio = $now.ToString("yyyy-MM-ddTHH:mm:ss")
       fechaFin = $now.AddDays(1).ToString("yyyy-MM-ddTHH:mm:ss")
       montoADescontar = 100.00
       publicado = $true
   } | ConvertTo-Json
   $adminHeaders = @{ Authorization = "Bearer $adminToken" }
   Invoke-RestMethod -Method Post -Uri http://localhost:8080/descuentos `
       -Headers $adminHeaders -ContentType application/json -Body $discount
   ```
3. Iniciá sesión como `smoke-cliente`, agregá la película al carrito y verificá `GET /carrito`. Todas las llamadas usan el gateway de puerto 8080 y el access token de la sesión.
4. Confirmá la compra con `POST /carrito/comprar` (alias compatible) o `POST /compras`. Compras consulta Carrito, Catálogo y Descuentos, reserva y confirma stock, guarda el checkout y vacía el carrito. Una respuesta `202` indica que el resultado aún está pendiente de reconciliación; no asumir que ya se confirmó.
5. Abrí Mailpit en `http://localhost:8025` y verificá el comprobante dirigido al email del usuario. La entrega SMTP puede ser ambigua ante una caída entre el envío y el registro local; la integración no promete exactly-once externo.
6. La SPA no tiene actualmente un formulario de ratings. Con el access token de la sesión `smoke-cliente`, publicá el voto y consultá la proyección:

   ```powershell
   $clientHeaders = @{ Authorization = "Bearer $clientToken" }
   $rating = @{ estrellas = 5; comentario = "Prueba local" } | ConvertTo-Json
   Invoke-RestMethod -Method Post -Uri "http://localhost:8080/ratings/peliculas/$idPelicula" `
       -Headers $clientHeaders -ContentType application/json -Body $rating
   Invoke-RestMethod -Uri "http://localhost:8080/ratings/peliculas/$idPelicula" -Headers $clientHeaders
   ```

   Consultá luego `GET /peliculas/{idPelicula}` hasta que Catálogo refleje el promedio y la cantidad actualizados por RabbitMQ.

Los endpoints `GET /compras`, `GET /usuarios/me`, `GET /descuentos/vigentes?peliculaIds={id}` y las rutas de ratings quedan también disponibles en `http://localhost:8080`; la autorización final y el aislamiento por usuario los aplican los servicios propietarios. Para comprobarlos con un access token ya obtenido por el navegador:

```powershell
$env:SMOKE_BEARER_TOKEN = Read-Host "Pegá el access token local"
.\scripts\smoke-compose.ps1
Remove-Item Env:SMOKE_BEARER_TOKEN
```

El smoke script comprueba health de los trece contenedores, publicación del gateway y frontend, descubrimiento OIDC y el catálogo público; con `SMOKE_BEARER_TOKEN`, además comprueba las rutas protegidas principales. No realiza una compra ni crea datos.

## Diagnóstico y apagado

```powershell
docker compose logs --tail 200 gateway catalogo-service carrito-service compras-service usuarios-service descuentos-service ratings-service notificaciones-service
docker compose ps
docker compose down
```

La administración de RabbitMQ está en `http://localhost:15672`; las credenciales son las del `.env`. El health de cada aplicación se expone internamente en `/actuator/health`.
