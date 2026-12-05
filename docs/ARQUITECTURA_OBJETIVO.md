# Arquitectura objetivo

## Estado de esta especificación

- **Implementado:** SPA React/Vite, gateway Spring Boot, siete servicios Maven independientes, persistencia por servicio, checkout distribuido, RabbitMQ, replica set MongoDB, proyecciones y notificaciones.
- **Validado localmente:** las nueve imágenes Docker se construyen; Compose levanta la infraestructura y los servicios con health checks; smoke checks y las ocho suites Maven pasan.
- **Pendiente:** decisiones que continúan en borrador (incluidos queue type/DLX, garantías operativas y reglas de descuentos), ejecución manual del E2E autenticado y adecuación a despliegue productivo. La validación local no implica certificación productiva.

## Contención de cambios

Keycloak se mantiene como identidad compartida por todos los servicios. Compose monta `infra/keycloak/realm-export.json` de solo lectura y no lo modifica ni reinicia; los secretos locales se proporcionan por `.env`, excluido de Git.

## Repositorio recomendado

Se recomienda **un repositorio único con aplicaciones Maven independientes** en una fase inicial:

```text
/
├── app/                         # SPA React/Vite
├── services/*/                  # Siete proyectos Maven, cada uno con Dockerfile
├── infra/keycloak/              # Realm exportado, conservado y montado read-only
├── docs/
│   ├── diagramas_c4.md
│   ├── ARQUITECTURA_OBJETIVO.md
│   ├── MAPA_DEPENDENCIAS.md
│   ├── PLAN_MIGRACION.md
│   ├── CONTRATOS_EVENTOS.md
│   └── DECISIONES_ARQUITECTURA.md
├── Dockerfile                   # Monolito/gateway
├── docker-compose.yml
└── pom.xml                      # Monolito transitorio hasta extraer las verticales
```

### Justificación

- Permite extraer verticales una a una sin modificar URLs públicas ni coordinar varios repositorios.
- Cada servicio tiene su propio `pom.xml` e imagen Docker independientemente desplegable.
- Evita duplicar documentación, configuración Keycloak, Compose y el frontend durante la migración.
- El Maven multi-module se puede adoptar después de estabilizar los límites y CI; no es requisito previo. Se evita ahora porque las dependencias compartidas del monolito dificultarían ownership claro y un módulo padre puede esconder acoplamiento.

## Responsabilidades de REST y RabbitMQ

- **REST:** corresponde a validaciones autoritativas y operaciones exigentes de consistencia: consultar Catálogo al agregar, validar precio/stock, reservar stock de forma atómica, confirmar o liberar una reserva, obtener carrito y persistir el resultado de compra.
- **RabbitMQ:** está integrado mediante el exchange durable `almacen.eventos`, eventos persistentes y publisher confirms/returns según `docs/CONTRATOS_EVENTOS.md`. Catálogo y Ratings usan Outbox; Carrito, Catálogo y Notificaciones consumen las proyecciones/efectos previstos. La selección de tipo de cola y garantías operativas de DLX siguen pendientes.
- Los eventos no sustituyen respuestas REST ni reservas de stock. La proyección de Carrito puede mostrar datos cacheados, pero no determina el precio ni stock autorizados.
- El gateway mantiene las rutas HTTP actuales y dirige las verticales extraídas a sus servicios independientes.

## Identidad y autorización entre servicios

- **Implementado actualmente:** el frontend usa Keycloak OIDC con el realm `almacen-peliculas`, cliente `almacen-frontend`, `check-sso` y PKCE S256. El gateway y los servicios operan como Resource Servers sin sesión, validan JWT mediante issuer/JWKS y convierten los roles de `resource_access[almacen-frontend].roles` en authorities propias, incluidas las `*-permission-*`. `usuarios-service` resuelve el perfil por `sub`.
- **Implementado:** cada servicio expone sus recursos como Resource Server y autoriza con permisos mínimos. Compras conserva el `sub` para aislar checkout e historial; sus llamadas REST propagan el JWT del usuario para que Catálogo, Carrito y Descuentos validen la identidad y los permisos existentes.
- **Pendiente de aprobación:** la implementación actual propaga el JWT del usuario desde Compras a Catálogo, Carrito y Descuentos y usa los permisos existentes. No se agregaron scopes, clientes ni credenciales de servicio-a-servicio al realm. Si futuras operaciones no deben depender de permisos del usuario, deberá decidirse y configurarse una identidad de servicio; esta decisión sigue pendiente.

## Ownership por vertical

| Vertical | Estado actual | Responsabilidad objetivo | Persistencia objetivo |
|---|---|---|---|
| Catálogo | Implementado | Películas, actores, directores, búsqueda, stock y publicación de cambios | H2/JPA independiente |
| Usuarios | Implementado | Perfil de aplicación vinculado a `sub`; Keycloak conserva autenticación, credenciales y administración de roles | H2/JPA independiente |
| Carrito | Implementado | Carrito e ítems del usuario, cantidad, total y proyección de catálogo | H2/JPA independiente |
| Compras | Implementado | Reserva/confirmación de stock, checkout idempotente, historial, snapshot y Outbox | MongoDB con replica set `rs0` en Compose |
| Ratings | Implementado | Voto único inmutable por usuario/película, consulta y publicación; Catálogo proyecta promedio/cantidad | H2/JPA independiente |
| Descuentos | Implementado | Administración y consulta REST de descuentos fijos por película con vigencia; Compras los aplica al checkout | H2/JPA independiente |
| Notificaciones | Implementado | Consumir compras confirmadas y registrar entrega idempotente por SMTP; WhatsApp futuro | H2/JPA para registro de entregas |

## Modelo implementado de reserva de stock

El servicio Catálogo y Compras implementan el flujo REST síncrono de reserva temporal, confirmación y liberación compensatoria descrito abajo. Se mantiene como implementación técnica de borrador, no como decisión arquitectónica aprobada: la duración exacta del TTL y las reglas de reconciliación/compensación aún requieren validación y deben mantenerse coherentes con `CONTRATOS_EVENTOS.md`.

1. Compras autentica al solicitante, usa su `sub` y persiste/recupera un registro de checkout con clave idempotente antes de llamar a otros servicios. Luego obtiene el carrito, valida precios/disponibilidad actuales con Catálogo y consulta descuentos vigentes por REST.
2. Compras pide a Catálogo una reserva atómica de todos los ítems usando el identificador idempotente del checkout. Catálogo es el único propietario de stock, valida todas las unidades y crea la reserva en una transacción local. La consulta de disponibilidad no equivale a reservar. Catálogo asigna y controla el vencimiento; la duración exacta del TTL está pendiente.
3. Compras guarda en MongoDB la compra con snapshots y estado `PENDING_STOCK_CONFIRMATION`. Si esta escritura falla después de reservar, Compras solicita liberar idempotentemente la reserva. Si no puede conocer el resultado de la liberación, conserva el checkout para reintento/reconciliación; el vencimiento de Catálogo es la salvaguarda final.
4. Una vez persistida la compra intermedia, Compras solicita a Catálogo confirmar la reserva. Catálogo solo confirma una reserva aún válida; la operación es idempotente y convierte las unidades reservadas en descuento definitivo. Una respuesta ambigua se resuelve consultando/reintentando el estado por el mismo identificador, no liberando a ciegas.
5. Si Catálogo confirma, Compras marca la compra `CONFIRMED` y registra el evento Outbox en la misma transacción de MongoDB. Si Catálogo rechaza la confirmación o la reserva ya expiró/liberó, Compras no publica el evento, marca el checkout como fallido/expirado y libera la reserva solo si Catálogo todavía la reporta activa.
6. Después de la confirmación, Compras vacía el carrito de forma idempotente. Un fallo de limpieza no revierte la compra ni el stock confirmado: el checkout queda confirmado y la limpieza se reintenta/reconcilia sin permitir una compra duplicada.

Así se distinguen consulta, reserva y confirmación de compra. No se libera una reserva cuyo estado de Catálogo sea confirmado. Si el servicio cae después de confirmar stock pero antes de finalizar la compra en MongoDB, un reconciliador consulta el estado de la reserva y completa la transición pendiente; no intenta compensar una venta ya confirmada. La política exacta de estados, TTL y reconciliación sigue siendo propuesta y pendiente de aprobación.

## Consistencia entre MongoDB y RabbitMQ

Compras implementa el patrón **Transactional Outbox** para `compras.compra.realizada`: solo al cambiar la compra a `CONFIRMED`, escribe ese cambio y la entrada outbox pendiente en una transacción de MongoDB. El evento no se crea para una compra pendiente, fallida o expirada. Un publicador separado entrega el evento a RabbitMQ y marca su estado; un confirm del broker no significa que el consumidor ya lo haya procesado.

`AFTER_COMMIT` puede usarse como disparador simple para publicar, pero no garantiza entrega: existe una ventana de pérdida si el proceso cae después del commit y antes de publicar. El outbox permite reintentar, pero no garantiza procesamiento exactamente una vez; los consumidores deben ser idempotentes. Compose inicia MongoDB como replica set `rs0` para permitir transacciones; la configuración de producción sigue pendiente.

## Frontend y API

El frontend React queda en `app/` y consume el monolito/gateway en el puerto 8080. El gateway conserva los alias legacy y proxeá las rutas de Catálogo, Carrito, Compras, Usuarios, Descuentos y Ratings; las llamadas internas reenvían el Bearer JWT para que cada servicio aplique su propia autorización. Notificaciones no expone una API funcional al frontend.

Rutas que deben conservarse mientras exista compatibilidad:

- `/peliculas`, `/peliculas/{id}`, `/peliculas/actores`, `/peliculas/directores`.
- `/carrito`, `/carrito/agregar/{idPelicula}`, `/carrito/items/{idItemCarrito}`, `/carrito/cantidad`, `/carrito/total`, `/carrito/comprar`.

Las rutas objetivo nuevas deberán coexistir temporalmente: por ejemplo `/compras`, `/compras/{id}` e endpoints de stock documentados en el C4. No se debe eliminar una ruta antigua hasta comprobar el frontend y las pruebas.

## Infraestructura

`docker-compose.yml` orquesta el gateway, frontend, los siete servicios y la infraestructura de desarrollo (Keycloak, RabbitMQ, MongoDB y Mailpit). El archivo de realm se monta de solo lectura y no se modifica al iniciar el stack. Las imágenes de las aplicaciones usan builds multi-stage; solo gateway, frontend y dependencias de desarrollo publican puertos en loopback.

Los servicios Spring exponen únicamente `/actuator/health` y Compose espera sus dependencias saludables antes de iniciar consumidores o gateway. Las aplicaciones usan issuer externo `http://localhost:9090/realms/almacen-peliculas` para validar el claim `iss` de los tokens y recuperan JWKS por DNS interno Docker. MongoDB inicia como replica set `rs0` antes de Compras. Cada base H2, MongoDB y RabbitMQ tiene volumen persistente independiente; Mailpit recibe el SMTP de Notificaciones. `.env.example` documenta credenciales estrictamente locales y no debe reutilizarse fuera de desarrollo.

## Persistencia objetivo

- Catálogo: H2/JPA en desarrollo; JPA para el modelo; ownership exclusivo.
- Usuarios: perfil local mínimo en H2/JPA, servido por `usuarios-service`.
- Carrito: H2/JPA; referencia por ID externo, no entidad JPA de Película.
- Compras: MongoDB; documento agregado que conserva snapshot de cliente, ítems, precios y descuentos.
- Ratings y Descuentos: H2/JPA salvo decisión explícita de despliegue.

## Límites que deben desaparecer

- `PeliculaService` no podrá conservar referencias JPA desde Carrito/Compras.
- `CarritoService` no podrá depender de `PeliculaRepository`, `CompraRepository`, `ClienteRepository` ni entidades de Película/Compra en su dominio.
- Como precondición propuesta de migración, separar dentro del monolito el agregado JPA `Cliente` de Carrito y Compra antes de extraer servicios o habilitar RabbitMQ; sustituir esas relaciones por `sub`/IDs y snapshots propios.
- Compras no podrá depender de entidades JPA de Cliente, Película o ItemCarrito.
- Catálogo no podrá depender de Carrito ni Compras.
- Descuentos no deberá residir como relación JPA dentro de `Pelicula`.
- Ningún servicio debe acceder a una tabla/base privada de otro servicio.
