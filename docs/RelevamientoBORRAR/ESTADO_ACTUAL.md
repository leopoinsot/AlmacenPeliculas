# Estado actual del proyecto

**Alcance:** auditoría de Fase 0. Este documento describe el código y la configuración presentes en el checkout inspeccionado; no declara implementadas las capacidades que solo figuran en el C4 o en los requerimientos.

**Fecha de revisión:** 2026-12-02.

## Resumen ejecutivo

El repositorio contiene una SPA React y una única aplicación Spring Boot/Maven. El backend implementa el catálogo y un flujo básico de carrito/compra usando una única persistencia relacional H2. Keycloak está integrado para autenticación de la SPA y validación de JWT en el backend. El compose actual solo define Keycloak.

La arquitectura C4 documenta siete servicios, bases independientes, MongoDB, RabbitMQ y notificaciones SMTP; estos componentes no están implementados en el código inspeccionado. No se encontraron dependencias AMQP/Mongo/SMTP, productores, consumidores, contratos de eventos ni servicios desplegables independientes.

El backend y el build frontend pasan en el estado actual del checkout. Eso demuestra compilación y tests existentes, no integración de extremo a extremo. La cobertura global JaCoCo observada es 83% de líneas y 57% de ramas, por debajo del objetivo de 90%.

## Estructura simplificada encontrada

```text
/
├── app/                         # SPA React + Vite
│   ├── src/auth/                # keycloak-js, contexto y protección visual
│   ├── src/componentes/
│   ├── src/pages/               # catálogo, detalle, administración, carrito
│   └── src/services/             # cliente HTTP y servicios de catálogo/carrito
├── docs/
│   ├── diagramas_c4.md
│   ├── esquemas_bases_datos.md
│   ├── requerimientos.md
│   ├── historias-de-usuario/
│   ├── requerimiento-de-prueba/
│   └── casos-de-prueba/
├── infra/keycloak/realm-export.json
├── src/main/java/org/unrn/peliculas/
│   ├── controller/
│   ├── model/{dto,entity,exception}/
│   ├── repository/
│   ├── security/
│   └── service/
├── src/main/resources/
│   ├── application.properties
│   └── data.sql
├── src/test/java/               # un módulo, 16 clases de test
├── docker-compose.yml           # solo Keycloak
├── pom.xml                      # un proyecto Maven
└── .gitlab-ci.yml
```

No hay módulos Maven por vertical, Dockerfiles de los servicios ni directorios de implementación separados para Usuarios, Compras, Ratings, Descuentos o Notificaciones. Hay dos clases de entrada, pero `MainPeliculas` también inicia la misma `AlmacenDePeliculas`; no constituyen dos aplicaciones desplegables.

## Auditoría por vertical

| Vertical del C4 | Estado comprobado en código | Persistencia / comunicación |
|---|---|---|
| Catálogo | Implementa alta, listado paginado y detalle de películas; edición y eliminación; alta/baja de actores y directores. Ordena el listado por `fechaSalida` descendente. No hay búsqueda dedicada ni endpoint de stock separado. | Entidades y repositorios JPA dentro de la misma aplicación y datasource H2. Sin publicación/consumo de eventos. |
| Usuarios y autenticación | Keycloak realiza el login. `ClienteIdentityService` resuelve o crea el perfil local usando `sub` y claims del JWT. No existe un servicio de Usuarios desplegable ni API de administración de perfiles. | Perfil `Cliente` guardado en la misma base H2. No hay sincronización de eventos de usuarios. |
| Carrito | Permite agregar, consultar, quitar ítems y consultar cantidad/total. No existe endpoint de modificación directa de cantidad ni de vaciado separado. Agregar reiteradamente crea ítems repetidos; la cantidad se representa por número de ítems. | Comparte `Cliente`, `Carrito`, `ItemCarrito` y los repositorios con el resto del backend. Consulta la entidad `Pelicula` localmente, no una API/proyección de Catálogo. |
| Compras | `POST /carrito/comprar` genera y persiste compras y detalles en JPA; valida carrito vacío y stock desde el modelo local y vacía el carrito. No hay API de historial ni detalle de compra. | `CompraRepository` usa JPA y la misma base H2; no es MongoDB ni un servicio independiente. No publica evento de compra. |
| Descuentos | Existen `Descuento` y una asociación opcional con `Pelicula`; el dominio calcula vigencia/monto y el precio descontado. No hay controlador, servicio de aplicación, repositorio de descuentos ni operaciones CRUD/publicación en frontend. | Misma persistencia relacional; no es un vertical. La aplicación del precio descontado se modela por película, mientras el requerimiento/C4 también habla de descuento del total de la compra. |
| Ratings | No se encontraron entidad, controlador, servicio, repositorio, ruta o pantalla de ratings. | No hay base ni eventos de ratings. |
| Notificaciones | No se encontraron servicio, envío SMTP, registro de entrega ni pantalla/configuración Mailpit. | Sin productor/consumidor de compra, broker o SMTP configurados. |

### Endpoints HTTP encontrados

| Método | Ruta | Función |
|---|---|---|
| GET | `/peliculas?page={page}` | Listado paginado |
| GET | `/peliculas/{id}` | Detalle |
| POST | `/peliculas` | Alta |
| PUT | `/peliculas/{id}` | Modificación |
| DELETE | `/peliculas/{id}` | Baja |
| GET/POST | `/peliculas/actores` | Consulta/alta de actores |
| DELETE | `/peliculas/actores/{id}` | Baja de actor |
| GET/POST | `/peliculas/directores` | Consulta/alta de directores |
| DELETE | `/peliculas/directores/{id}` | Baja de director |
| POST | `/carrito/agregar/{idPelicula}` | Agregar una unidad |
| GET | `/carrito`, `/carrito/cantidad`, `/carrito/total` | Consultas del carrito propio |
| DELETE | `/carrito/items/{idItemCarrito}` | Quitar un ítem propio |
| POST | `/carrito/comprar` | Confirmar compra |

No aparecen rutas `/compras`, búsqueda, stock, historial, ratings, descuentos o notificaciones. Swagger/OpenAPI está configurado; no se encontró Actuator.

## Estado funcional del frontend

La SPA React/Vite contiene catálogo, detalle, administración básica de películas, carrito, servicios HTTP centralizados y contexto de Keycloak. `keycloak-js` usa Authorization Code con PKCE S256; los tokens se obtienen mediante el adaptador y `apiFetch` centraliza las peticiones.

No se encontraron páginas/servicios de historial, ratings, descuentos ni notificaciones. El carrito presenta una cantidad por ítem aunque el DTO de dominio no representa una cantidad editable; el modelo actual agrega ítems repetidos.

**Desajuste de integración observado:** `SecurityConfiguration` exige `movie-permission-read` para `GET /peliculas/actores` y `/peliculas/directores`, pero las funciones frontend que consultan esos datos llaman `apiFetch` sin solicitar autenticación. La carga de datos auxiliares del formulario administrativo puede recibir 401/403 aunque el administrador haya iniciado sesión.

## Keycloak y seguridad

- Realm exportado: `almacen-peliculas`; cliente SPA público `almacen-frontend`, Authorization Code/PKCE S256 y roles client-side. El export define `catalogo:admin` y `carrito:cliente`, además de los permisos granulares compuestos agregados en el checkout actual.
- Spring Security configura OAuth2 Resource Server stateless y toma issuer/JWKS de propiedades. El converter restringe autoridades a `resource_access[client-id].roles`; las reglas HTTP definen permisos de lectura/escritura y denegación por defecto.
- El catálogo y detalle de películas son públicos. Las operaciones administrativas y el carrito requieren permisos; el frontend oculta rutas/acciones por permisos, sin sustituir el control backend.
- `CarritoController` toma el JWT validado y obtiene la identidad local desde `sub`; no recibe un cliente libremente en la petición. El dominio elimina un ítem buscándolo dentro del carrito resuelto para ese usuario.
- El realm exportado no demuestra que la instancia activa haya sido migrada ni que sus usuarios tengan los nuevos permisos. Esa asignación debe comprobarse contra el Keycloak usado al ejecutar el sistema.
- No se encontró validación explícita de audiencia (`aud`) del JWT en la configuración revisada; sí hay configuración de issuer y JWKS.
- CORS está configurado en Spring Security para un origen concreto y métodos/headers explícitos. El perfil `prod` requiere HTTPS para issuer/JWKS/frontend, pero no define datasource de producción.
- `application.properties` habilita H2 console, `show-sql` y `ddl-auto=update`. El perfil `application-prod.properties` solo requiere variables de Keycloak/CORS y no los reemplaza ni configura una base de producción. Activar `prod` por sí solo conserva esos valores de la configuración común.
- `data.sql` contiene un perfil local precargado con un dato de contacto personal codificado en el repositorio. Debe reemplazarse por datos de prueba ficticios antes de distribuir el proyecto.

## RabbitMQ y contratos de eventos

No hay dependencia Spring AMQP, configuración de broker, exchange, queue, binding, producer, listener, serialización, ACK/NACK, reintentos, DLQ o pruebas de mensajería en el código. Docker Compose tampoco levanta RabbitMQ.

El C4 sí representa RabbitMQ y nombra `almacen.eventos`, pero no se encontró un documento de contratos que especifique payloads/versiones, routing keys definitivas, idempotencia, retención/reintentos o tratamiento de fallos. El C4 propone, entre otros, eventos de compra y rating; ninguno está implementado. Por tanto no es posible verificar compatibilidad productor-consumidor ni confirmar publicación posterior al commit.

No se encontraron en el repositorio los materiales del profesor sobre RabbitMQ y MCP mencionados en el plan. Tampoco se indicó en esta tarea un enlace inequívoco a esos documentos. No se les atribuyen convenciones que no puedan comprobarse.

## Persistencia y Docker

- El único datasource configurado es H2 en memoria (`jdbc:h2:mem:testdb`), con JPA `ddl-auto=update`.
- MySQL figura como dependencia runtime, pero no hay configuración de datasource productivo ni servicio MySQL en Compose.
- Las entidades `Pelicula`, `Cliente`, `Carrito`, `Compra`, `DetalleCompra` y `Descuento` pertenecen al mismo contexto de persistencia. No hay ownership por vertical ni bases de datos independientes.
- El esquema documentado solo presenta catálogo; el C4 también propone H2 separados por servicio y MongoDB para compras. Ese diseño no coincide con la persistencia real.
- `../../docker-compose.yml` inicia únicamente Keycloak en `start-dev`, con import de realm y puerto local. No incluye persistencia/volumen para Keycloak, RabbitMQ, bases, backend, frontend ni Mailpit.
- `../../app/.env.example` contiene URLs de desarrollo local. No hay `.env` de aplicación trackeado; variables locales ignoradas no son auditables desde el repositorio.
- No se encontraron Dockerfiles para backend/frontend ni health checks.

## CI, pruebas y resultados de esta revisión

La suite actual tiene 16 clases de test (modelo, servicios, un test de repositorio, converter y controladores). Incluye pruebas unitarias, `@WebMvcTest` y una prueba de repositorio con H2. No se encontraron pruebas con broker real, Testcontainers, pruebas end-to-end ni un runner de pruebas frontend.

La configuración GitLab incluye análisis/detección de secretos, pero no define un job que ejecute `mvn test`, build frontend o pruebas de integración. El `../../pom.xml` configura JaCoCo con objetivo de 90%; el reporte generado en esta revisión marca **83% de líneas y 57% de ramas globales**. El objetivo no se cumple.

Comandos ejecutados sobre el checkout actual:

| Verificación | Resultado |
|---|---|
| `.\mvnw.cmd test` | Correcto: 119 tests, 0 fallos, 0 errores |
| `npm.cmd --prefix app run build` | Correcto |
| `npm.cmd --prefix app run lint` | Exit code 0; cinco advertencias de Oxlint |
| Reporte JaCoCo | 83% líneas / 57% ramas |

Las advertencias de lint son dos `react(only-export-components)`, dos `react(set-state-in-effect)` y una `react(immutability)` en `MovieForm.jsx`. No se inició ningún servicio ni se ejecutaron flujos HTTP de extremo a extremo. En una consulta de solo lectura al final de la auditoría, Compose mostró `keycloak` como `running`; no se verificó un login real ni la disponibilidad funcional del realm.

## Diferencias entre el C4 y la implementación

1. El contenedor C4 representa siete servicios backend independientes; el código es un único Spring Boot/Maven y una API.
2. El C4 asigna bases distintas por servicio, incluida MongoDB para Compras; en el código todas las entidades JPA usan H2 local.
3. El C4 detalla APIs de búsqueda/stock, Compras, Ratings y Descuentos; varias rutas y todos esos servicios están ausentes.
4. El C4 muestra eventos de compra y ratings sobre RabbitMQ; no existen componentes de mensajería implementados.
5. El C4 contempla SMTP y notificaciones; no hay servicio ni infraestructura de correo.
6. La compra actual descuenta stock en el mismo contexto JPA. No existe el cliente REST del Catálogo ni coordinación entre persistencias que describe el diagrama de componentes de Compras.
7. El C4 describe control optimista con `@Version` para stock; la entidad actual no declara versión ni bloqueo. La validación y reducción de stock por sí solas no serializan compras concurrentes.
8. El C4 describe descuento global de compra; el modelo actual asocia descuentos a películas y no expone gestión/publicación de descuentos.

## Hallazgos priorizados

| Prioridad | Severidad | Hallazgo basado en el código |
|---:|---|---|
| 1 | ALTO | La arquitectura RT-1 no está implementada: no hay verticales desplegables ni persistencia aislada; carrito, catálogo y compra comparten aplicación/modelo/base. |
| 2 | ALTO | RabbitMQ RT-2 no existe en dependencias, configuración ni código; no hay eventos, consumidor de proyección ni notificaciones. |
| 3 | ALTO | El stock puede sufrir sobreventa concurrente: no se observó `@Version`, bloqueo ni otra coordinación de concurrencia en la entidad/repositorio. |
| 4 | ALTO | Compras se guardan en H2/JPA; falta historial HTTP y la persistencia Mongo requerida por RT-10. No hay aislamiento del servicio Compras. |
| 5 | ALTO | Configuración productiva no está completa: `prod` no configura datasource y hereda H2 en memoria, consola H2, `show-sql` y `ddl-auto=update`. |
| 6 | ALTO | La cobertura observada es 83% de líneas/57% de ramas; CI no ejecuta la suite, por lo que RT-4 y RT-5 no están satisfechos. |
| 7 | MEDIO | El formulario administrativo consulta actores/directores sin autenticación desde React, aunque el backend exige permiso de lectura. |
| 8 | MEDIO | Ratings, historial, búsquedas, gestión/publicación de descuentos y notificaciones no están implementados; solo hay parte del modelo de dominio de descuentos. |
| 9 | MEDIO | No hay pruebas de integración real entre servicios/broker ni pruebas frontend; el build/lint no verifican flujos de negocio. |
| 10 | MEDIO | El build configura Java 26, no Java 21 como indica el plan. |
| 11 | BAJO | Compose solo inicia Keycloak en modo desarrollo; faltan persistencia de Keycloak, servicios, bases, broker, frontend, Mailpit y health checks. |

No se catalogó un hallazgo crítico que impida ejecutar la suite actual. Las prioridades altas representan brechas relevantes contra la arquitectura y aceptación objetivo, no una afirmación de que los servicios ausentes ya existieran.

## Plan de corrección recomendado

Orden sugerido para discutir y aprobar antes de implementar:

1. **Fase 1 — Contratos y decisiones:** reconciliar el C4 con el estado real; establecer ownership de dominios/bases y contratos/eventos, y acordar el flujo síncrono de compra/stock. Definir pruebas de aceptación incrementales.
2. **Fase 2 — Límite del servicio Catálogo:** separar primero el catálogo y su persistencia, manteniendo API/funciones verificadas; agregar stock concurrente con pruebas.
3. **Fase 3 — Carrito:** extraer su persistencia/servicio y resolver consulta confiable de precio/stock (REST o proyección/eventos conforme a la decisión de fase 1) y operaciones de cantidad.
4. **Fase 4 — Compras:** definir persistencia y APIs de historial; acordar manejo de stock, descuentos, fallos parciales e idempotencia antes de mover el flujo.
5. **Fase 5 — Keycloak y perfiles:** verificar el realm activo y permisos heredados; especificar si perfil de usuario requiere vertical propio sin duplicar identidad.
6. **Fases 6–8 — Descuentos, Ratings, Notificaciones y mensajería:** incorporar dominios ausentes según contratos aprobados; probar persistencia, eventos, errores y DLQ.
7. **Fase 9 — Frontend y entorno completo:** conectar cada API, corregir autenticación de consultas auxiliares, sumar compose reproducible/health checks y pruebas E2E.
8. **Fase 10 — CI, cobertura y documentación final:** ejecutar suites por vertical, integrar pruebas de broker y elevar cobertura medida contra el alcance aprobado.

## Decisiones que requieren confirmación antes de Fase 1

- Mantener como objetivo el C4 actual (incluido MongoDB en Compras y servicios separados) o aprobar cambios concretos al diagrama antes de diseñar contratos.
- Para Catálogo→Carrito, decidir entre REST en cada operación crítica y proyección local actualizada por eventos; una proyección implica definir consistencia y política para datos faltantes/desactualizados.
- Para compra, mantener llamadas síncronas para disponibilidad/descuento/stock como sugiere el C4 y acordar cómo resolver fallos entre servicios sin confirmar una compra parcial.
- Confirmar el alcance de descuentos: descuento único sobre total o descuento asociado a productos, acumulabilidad y representación del importe final.
- Proveer o identificar los documentos concretos del profesor sobre RabbitMQ y MCP para poder contrastar topología y patrones sin inferirlos.
- Confirmar si el objetivo técnico de Java 21 reemplaza la configuración actual del proyecto (Java 26).
- Definir si usuarios/roles de dominio deben tener API/perfil propio o si se mantiene Keycloak más perfil local mínimo.

## Estado del checkout

La auditoría y las pruebas se realizaron en un worktree con cambios pendientes de una tarea previa de Keycloak (incluye archivos modificados y nuevos). No se descartaron ni revirtieron esos cambios. Los resultados de build/test corresponden a ese estado del worktree, no necesariamente al último commit limpio.
