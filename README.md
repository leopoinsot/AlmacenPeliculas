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

| Microservicio    | Responsabilidad                                        | Puerto |
|------------------|--------------------------------------------------------|--------|
| `peliculas`      | ABM de películas, listado, detalle, búsqueda, stock    | 8081   |
| `usuarios`       | Perfil de cliente/administrador                        | 8082   |
| `carrito`        | Carrito de compras                                     | 8083   |
| `compras`        | Confirmación de compra, historial                      | 8084   |
| `ratings`        | Votos y comentarios de películas                       | 8085   |
| `descuentos`     | Promociones por rango de fechas                        | 8086   |
| `notificaciones` | Envío de emails de compra (solo consumidor de eventos) | 8087   |

## Autenticación con Keycloak

El frontend usa el flujo **Authorization Code + PKCE (S256)** como cliente público. Spring valida los access tokens JWT como Resource Server usando el issuer y las claves JWKS del realm; no hay contraseñas ni secretos de cliente en la SPA.

1. Levantá Keycloak e importá el realm local:

   ```powershell
   docker compose up -d keycloak
   ```

   La consola queda en `http://localhost:9090` (usuario/contraseña local por defecto: `admin`/`admin`). Estos valores son solo para desarrollo; antes de exponer el servicio, configurá `KEYCLOAK_ADMIN_PASSWORD`.

2. Iniciá la API desde la raíz:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

3. Iniciá la SPA:

   ```powershell
   cd app
   Copy-Item .env.example .env
   npm install
   npm run dev
   ```

   Las variables `VITE_KEYCLOAK_URL`, `VITE_KEYCLOAK_REALM` y `VITE_KEYCLOAK_CLIENT_ID` deben coincidir con el realm importado. `VITE_API_URL` apunta a la API Spring local.

El realm define el cliente público `almacen-frontend`, configurado con **Authorization Code + PKCE S256**, y dos client roles: `catalogo:admin` y `carrito:cliente`. `keycloak-js` mantiene los tokens en memoria, revisa la sesión al abrir la SPA y renueva el access token antes de enviarlo a la API; no se usa el flujo de contraseña ni se guarda ningún secreto en el navegador.

El grupo `clientes` se asigna por defecto al registrarse y recibe `carrito:cliente`; `administradores` recibe ambos roles. Para habilitar una cuenta de administración local:

1. Abrí `http://localhost:9090` e ingresá a la **consola de administración** con `admin` / `admin` (valores locales definidos en `docker-compose.yml`).
2. Seleccioná el realm `almacen-peliculas`, entrá a **Users**, y buscá o creá la cuenta que vas a usar en la SPA.
3. En la ficha del usuario, abrí **Groups → Join Group** y agregalo al grupo `administradores`.
4. Cerrá sesión en la SPA y volvé a ingresar. La barra mostrará `Administrador` y el enlace **Administración** cuando el token incluya `catalogo:admin`.

No uses el usuario `admin` de la consola para iniciar sesión en la tienda: es el administrador de Keycloak, no una cuenta de la aplicación. Para una cuenta existente también se puede mantener el grupo `clientes`; los permisos efectivos los otorgan los client roles del grupo `administradores`. Para validar una sesión, inspeccioná el **access token** y buscá `resource_access.almacen-frontend.roles`. La visibilidad de la SPA es solo presentación: Spring valida firma, issuer y roles antes de ejecutar cada operación protegida.

El grupo `clientes` puede acceder a `/carrito/**`; todos los usuarios pueden navegar el catálogo. Las operaciones de escritura del catálogo requieren `catalogo:admin`. El primer uso del carrito vincula la cuenta Keycloak por su `sub`; requiere `email`, `given_name` y `family_name`. Si el email está verificado y coincide con un perfil existente sin vínculo, se reutiliza ese perfil; de lo contrario se crea uno nuevo.

El catálogo y su detalle son públicos. Las operaciones de escritura del catálogo requieren `catalogo:admin`; todos los endpoints `/carrito/**` requieren `carrito:cliente` y resuelven el cliente desde el token, no desde un ID manipulable en la URL. La SPA oculta las secciones sin el rol correspondiente, pero la autorización efectiva siempre se aplica en el backend. Si se cambia el puerto o el realm, actualizar también las variables de backend `KEYCLOAK_ISSUER_URI`, `KEYCLOAK_JWK_SET_URI` y `KEYCLOAK_CLIENT_ID`.
