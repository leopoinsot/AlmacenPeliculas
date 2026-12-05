# El Almacén de Películas Online

Aplicación de venta de películas online, desarrollada a lo largo del cuatrimestre con **arquitectura de
microservicios** pensado desde el lado de Backend. Los clientes pueden explorar el catálogo, comprar películas y
calificarlas; los
administradores
mantienen actualizado el catálogo y las promociones.

## Stack tecnológico

| **Capa**                       | **Tecnología**                                           |
|--------------------------------|----------------------------------------------------------|
| **Front-end**                  | React (SPA monolítica)                                   |
| **Back-end**                   | Spring Boot (microservicios)                             |
| **Persistencia**               | H2/MySQL (relacional, por servicio) · NoSQL (documental) |
| **Mensajería asíncrona**       | RabbitMQ                                                 |
| **Autenticación/Autorización** | Keycloak (OIDC)                                          |
| **Tests**                      | JUnit · Mockito                                          |
| **Metodología**                | Scrum                                                    |

## Dependencias en Frontend

* **Vite:** 8.3.0
* **React:** 19.2.18
* **Oxlint:** 1.81.0
* **ViteJS / Plugin React:** 6.1.1
* **react-dom:** 19.2.8
* **react-hook-form:** 7.88.0
* **react-router-dom:** 7.18.3
* **keycloak-js:** cliente OIDC con Authorization Code + PKCE (S256)
* **tailwindcss**: 4.3.3
* **tailwindcss/vite**: 4.3.3

## Dependencias en Backend

| **Dependencias**             | **Nombre**                                              | **Versión** |
|------------------------------|---------------------------------------------------------|-------------|
| **JDK**                      | Oracle OpenJDK                                          | 26.0.1      |
| **Base de datos en memoria** | H2                                                      | runtime     |
| **Base de datos en disco**   | MySQL                                                   | runtime     |
| **Documentación**            | Swagger (Springdoc Openapi MVC)                         | 3.1.0       |
| **Dependencias Spring**      | Spring Boot Starter (WebMVC, Data, JPA)                 | 4.1.0       |
| **Reporte de cobertura**     | JaCoCo                                                  | 0.8.15      |
| **Autenticación**            | Spring Security OAuth2 Resource Server + Keycloak (OIDC/JWT) | —           |
| **Testing**                  | JUnit Jupyter (Dependencia de Spring Boot Starter Test) | 6.0.3       |

## Arquitectura

El sistema se pensó dividido en 7 microservicios, cada uno dueño exclusivo de su base de datos, comunicados de forma
síncrona (REST) cuando se necesita consistencia inmediata y de forma asíncrona (RabbitMQ) para efectos secundarios que
toleran demora. Pueden cambiar los microservicios en el diseño conforme avance el proyecto.

| Aplicación | Responsabilidad | Puerto interno |
|---|---|---:|
| `gateway` | Entrada HTTP, compatibilidad de rutas y propagación del JWT | 8080 |
| `catalogo-service` | ABM de películas, búsquedas, stock y proyección de ratings | 8081 |
| `carrito-service` | Carrito de compras y proyección de catálogo | 8082 |
| `compras-service` | Checkout, confirmación de stock e historial | 8083 |
| `usuarios-service` | Perfil de aplicación vinculado al `sub` de Keycloak | 8084 |
| `descuentos-service` | Administración y consulta de promociones | 8085 |
| `ratings-service` | Votos y comentarios de películas | 8086 |
| `notificaciones-service` | Consumidor de compras y envío de emails | 8087 |

En Compose solo se publican el gateway (`8080`) y la SPA (`5173`); los puertos de los microservicios son internos a la red Docker.

## Autenticación con Keycloak

### Diseño y referencias

La SPA es un cliente público OIDC y usa **Authorization Code + PKCE S256** con `keycloak-js`; nunca usa password grant ni guarda tokens en `localStorage`/`sessionStorage`. Keycloak inicializa antes del montaje de React, conserva tokens en memoria y `getAccessToken()` los renueva antes de cada llamada protegida. `apiFetch` centraliza las llamadas y rechaza destinos fuera de `VITE_API_URL`, evitando filtrar el bearer token a hosts externos.

Spring funciona como **OAuth2 Resource Server stateless**: su decoder valida la firma con las claves JWKS, `iss` con `issuer-uri` y las restricciones temporales estándar del JWT. `KeycloakGrantedAuthoritiesConverter` procesa solamente `resource_access[KEYCLOAK_CLIENT_ID].roles`, descarta claims mal formados y deduplica autoridades. El backend aplica denegación por defecto y devuelve 401 para peticiones protegidas anónimas y 403 cuando falta el permiso.

La propuesta toma del ejemplo Spring el uso de `hasAuthority` por operación y del React el hook de permisos/guards de rutas. Se conserva `keycloak-js` en lugar de sustituirlo por `react-oidc-context`, porque ya es el adaptador oficial configurado en esta SPA. Referencias inspeccionadas: [Spring SecurityConfiguration](https://github.com/hmunoz/springboot-sso/blob/main/catalog-service/src/main/java/ar/unrn/video/catalog/config/SecurityConfiguration.java), [converter Spring](https://github.com/hmunoz/springboot-sso/blob/main/catalog-service/src/main/java/ar/unrn/video/catalog/config/KeycloakGrantedAuthoritiesConverter.java), [MovieResource](https://github.com/hmunoz/springboot-sso/blob/main/catalog-service/src/main/java/ar/unrn/video/catalog/rest/MovieResource.java), [usePermissions React](https://github.com/hmunoz/react-sso/blob/main/src/hooks/usePermissions.ts) y [cliente API React](https://github.com/hmunoz/react-sso/blob/main/src/api/client.ts). El converter de referencia recorre roles realm y roles de varios clientes; este proyecto restringe la conversión al client ID configurado. No se copia su configuración CORS comodín con credenciales, ya que el ejemplo permite cualquier origen.

### Roles y permisos del realm

Los client roles funcionales se conservan. Se modelan como roles compuestos para que los grupos actuales sigan asignando únicamente roles de alto nivel:

| Grupo | Client roles asignados | Permisos efectivos |
|---|---|---|
| `clientes` (grupo por defecto) | `carrito:cliente` | `cart-permission-read`, `cart-permission-add`, `cart-permission-delete`, `cart-permission-purchase` |
| `administradores` | `catalogo:admin`, `carrito:cliente` | Los cuatro `movie-permission-*` y los cuatro `cart-permission-*` |

`catalogo:admin` compone `movie-permission-read/create/update/delete`. `carrito:cliente` compone `cart-permission-read/add/delete/purchase`. Los permisos son client roles del cliente `almacen-frontend`; no se usan grupos como autoridades ni se duplican permisos en realm roles. El claim `groups` no es necesario: la autorización se basa únicamente en roles firmados en el access token.

La definición para realms nuevos está en `infra/keycloak/realm-export.json`. **Keycloak no actualiza un realm existente al volver a importar el mismo nombre**, por lo que desplegar el JSON no migra automáticamente la instancia activa. Para actualizarla sin borrar usuarios ni asignaciones, desde la consola del realm `almacen-peliculas`:

1. En **Clients → almacen-frontend → Roles**, creá los ocho roles de permiso indicados arriba.
2. Editá `catalogo:admin` y agregale como **composite roles** los cuatro `movie-permission-*`.
3. Editá `carrito:cliente` y agregale los cuatro `cart-permission-*`.
4. Verificá que `administradores` conserve `catalogo:admin` y `carrito:cliente`, y `clientes` conserve `carrito:cliente`.
5. Cerrá e iniciá sesión para obtener un token nuevo. En el access token, revisá `resource_access.almacen-frontend.roles` y confirmá que incluya los permisos heredados.

Los dos roles base y ambos grupos fueron verificados en la instancia local al momento de la auditoría; todavía no tenía los permisos ni composites. No cambies roles en producción sin hacer primero la migración equivalente y comprobar las asignaciones de grupos.

### Matriz de autorización de la API

| Método y ruta | Acceso |
|---|---|
| `GET /peliculas`, `GET /peliculas/{id}` | Público; el catálogo conserva el acceso anónimo |
| `GET /peliculas/actores`, `GET /peliculas/directores` | `movie-permission-read` |
| `POST /peliculas`, `POST /peliculas/actores`, `POST /peliculas/directores` | `movie-permission-create` |
| `PUT /peliculas/{id}` | `movie-permission-update` |
| `DELETE /peliculas/{id}`, `/peliculas/actores/{id}`, `/peliculas/directores/{id}` | `movie-permission-delete` |
| `GET /carrito`, `/carrito/cantidad`, `/carrito/total` | `cart-permission-read` |
| `POST /carrito/agregar/{idPelicula}` | `cart-permission-add` |
| `DELETE /carrito/items/{idItemCarrito}` | `cart-permission-delete` |
| `POST /carrito/comprar` | `cart-permission-purchase` |

No existe actualmente un endpoint para modificar directamente la cantidad de un item; por eso no se agregó un permiso de cantidad no respaldado por una operación real. Swagger UI y `/v3/api-docs` son públicos para documentación; el esquema OpenAPI marca las operaciones protegidas como Bearer JWT. No hay endpoints Actuator ni endpoints de autenticación en esta API; Keycloak es el servidor de identidad separado. Cualquier ruta nueva queda denegada hasta que se agregue explícitamente a las reglas.

### Aislamiento del carrito

Los endpoints no reciben un ID de cliente. `CarritoController` toma el `Jwt` validado, `ClienteIdentityService` resuelve el perfil local exclusivamente por `sub` y `CarritoService` opera sobre ese cliente. Al eliminar un item, el dominio busca el ID dentro de los items del carrito ya resuelto para ese usuario; un ID de otro carrito no coincide y no da acceso al recurso. Las autorizaciones por permiso no sustituyen esta comprobación de propiedad.

### CORS, configuración local y producción

CORS se configura una sola vez en `SecurityConfiguration`: el origen local permitido por defecto es `http://localhost:5173`, los métodos son `GET/POST/PUT/DELETE/OPTIONS` y los headers permitidos son `Authorization`, `Content-Type` y `Accept`. No se exponen headers ni se habilitan cookies (`allowCredentials` queda desactivado). `OPTIONS` queda habilitado para preflight. El perfil local usa HTTP únicamente sobre loopback.

Para iniciar Keycloak local, definí una contraseña antes de `docker compose up -d keycloak`; Compose ya no trae una contraseña por defecto y publica el puerto solo en loopback:

```powershell
$env:KEYCLOAK_ADMIN_PASSWORD = Read-Host "Contraseña local del administrador de Keycloak"
docker compose up -d keycloak
Remove-Item Env:KEYCLOAK_ADMIN_PASSWORD
```

La consola local está en `http://localhost:9090`. El usuario administrador de Keycloak sirve para gestionar el realm, no para iniciar sesión en la tienda. Para dar permisos a una persona, agregá su usuario real al grupo `administradores`; no le asignes el usuario de la consola.

La API local se inicia desde la raíz con `.\mvnw.cmd spring-boot:run`. Para la SPA:

```powershell
cd app
Copy-Item .env.example .env
npm install
npm run dev
```

En `.env`, `VITE_KEYCLOAK_URL`, `VITE_KEYCLOAK_REALM`, `VITE_KEYCLOAK_CLIENT_ID` y `VITE_API_URL` deben ser URLs alcanzables por el navegador. Los valores del `.env.example` son solo de desarrollo local.

Para la API en producción, activá `SPRING_PROFILES_ACTIVE=prod` y configurá obligatoriamente `KEYCLOAK_ISSUER_URI`, `KEYCLOAK_JWK_SET_URI`, `KEYCLOAK_CLIENT_ID` y `FRONTEND_ORIGIN`. El perfil falla al arrancar si falta una variable, si Keycloak/JWKS/frontend no usan HTTPS o si el JWKS no corresponde a la ruta del mismo realm del issuer. Configurá la SPA con `VITE_KEYCLOAK_URL` y `VITE_API_URL` HTTPS, un cliente Keycloak con redirect URIs exactas y TLS terminado correctamente. No uses `start-dev` ni credenciales de desarrollo fuera de localhost; secretos de producción deben venir de un gestor de secretos, no del repositorio.

### Pruebas y verificación manual

El backend prueba la extracción segura de authorities, roles de cliente distintos, permisos múltiples y duplicados, claims inválidos, respuestas 401/403, preflight CORS, acciones administrativas y aislamiento por identidad/item. Ejecutá `.\mvnw.cmd test`. El frontend no tiene actualmente un runner de pruebas instalado; se valida con `npm run build` y `npm run lint`, sin agregar otro framework.

1. Iniciá sesión con un usuario de `clientes`, abrí el catálogo y agregá una película al carrito; `GET /carrito` debe responder con el carrito de ese `sub`.
2. Probá un usuario autenticado sin el permiso concreto: el endpoint debe responder 403; sin token, debe responder 401.
3. Con `administradores`, comprobá alta, edición y eliminación de película; el token debe incluir los permisos heredados.
4. Copiá un `idItemCarrito` de otra cuenta y usalo en `DELETE /carrito/items/{id}`: no debe eliminar ni revelar el item ajeno.
5. Desde un origen no configurado, el preflight CORS debe rechazarse.

### Entorno integrado con Docker Compose

Para construir y levantar el frontend, el gateway, los siete servicios y la infraestructura local, seguí la [guía de despliegue y pruebas integrales](docs/GUIA_DESPLIEGUE_Y_PRUEBAS.md). Incluye comandos PowerShell, credenciales locales descartables, smoke checks y el recorrido E2E de checkout, correo y ratings.
