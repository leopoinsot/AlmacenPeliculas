# Mapa de dependencias

## Estado

- **Implementado:** dependencias monolíticas JPA y identidad Keycloak observadas en clases reales.
- **Diseñado:** límites por vertical y reemplazo de referencias entre entidades por IDs/contratos.
- **Pendiente:** validación autoritativa REST versus proyección, protocolo de reserva/compensación, autenticación servicio-a-servicio y alcance del servicio Usuarios.

## Mapa por clase

| Clase actual | Vertical actual | Dependencias reales | Acción en la migración |
|---|---|---|---|
| `PeliculaController` | Catálogo | `IPeliculaService`; OpenAPI/security | Mover intactas las rutas HTTP a Catálogo; dividir stock en controller propio |
| `PeliculaService` / `IPeliculaService` | Catálogo | `PeliculaRepository`, `ActorRepository`, `DirectorRepository` | Mover a Catálogo; agregar búsqueda, stock y publicación |
| `PeliculaRepository` | Catálogo | JPA/H2, entidad `Pelicula` | Mover a base Catálogo |
| `ActorRepository` / `DirectorRepository` | Catálogo | JPA/H2 y entidades relacionadas | Mover junto con Catálogo |
| `Pelicula`, `Actor`, `Director` | Catálogo | Relaciones ManyToMany; `Pelicula` referencia `Descuento` | Mover; quitar relación JPA con Descuentos |
| `PeliculaDTO`, `ActorDTO`, `DirectorDTO` | Catálogo | Serialización del catálogo | Conservar DTOs públicos y versionar internamente |
| `Formato`, `Genero` | Catálogo/DTO compartido | Usados por `Pelicula` y `PeliculaDTO` | Mover o extraer como contrato compartido/versionado |
| `CarritoController` | Carrito/Compra transversal | `ICarritoService`, `ClienteIdentityService`, JWT | Separar endpoints de carrito y compra; conservar compatibilidad |
| `CarritoService` / `ICarritoService` | Carrito con compra acoplada | `ClienteRepository`, `CompraRepository`, `PeliculaRepository`, entidades de usuario/carrito | Separar compra; quitar referencias a Película/Compra; resolver snapshot vía integración |
| `Carrito`, `ItemCarrito` | Carrito | `Cliente`, `Pelicula`, `Compra`, `DetalleCompra` | Conservar carrito e ítems; reemplazar Película por `peliculaId` + snapshot local |
| `CarritoRepository` / `ItemCarritoRepository` | Carrito | JPA/H2 | Mover a base Carrito |
| `Cliente` | Usuarios/Carrito/Compras | `Carrito`, `Compra`, claims Keycloak | Mover perfil mínimo a Usuarios; el carrito solo conserva `subject`/clienteId |
| `ClienteRepository` | Usuarios/identidad | JPA/H2, vínculo `keycloakSubject` | Mover a Usuarios o mantener adapter mínimo durante transición |
| `ClienteIdentityService` | Usuarios/seguridad | JWT `sub`, perfil y `ClienteRepository` | Conservar en puente; reemplazar por resolución local por `sub` sin entidad compartida |
| `Compra`, `DetalleCompra`, `CompraRepository` | Compras | JPA/H2, `Cliente` y `Pelicula` | Migrar a documento MongoDB; crear aggregate/snapshot propio |
| `CompraDTO`, `DetalleCompraDTO` | Compras/compatibilidad | Incluyen cliente y película completa | Separar eventos; conservar DTO HTTP de compatibilidad |
| `Descuento`, `DescuentoDTO` | Descuentos | `peliculaId` como referencia externa; monto fijo y vigencia | Persistir en `descuentos-service`; Compras consulta descuentos vigentes por REST |
| `Rating`, `RatingRepository` | Ratings | `sub` del votante y `peliculaId`; sin relación JPA a Catálogo | Persistir voto único/inmutable y emitir Outbox; Catálogo deduplica y proyecta promedio |
| `NotificationDelivery` | Notificaciones | `compraId`, `eventId`, estado/fecha de entrega | Registrar deduplicación y enviar comprobante por SMTP; no persistir credenciales de usuario |
| `PeliculaNotFoundException`, `GlobalExceptionHandler`, `ErrorResponse` | Catálogo/infra | Lógica distribuida incompleta | Mantener errores por servicio; armonizar códigos y payload |
| `SecurityConfiguration`, converter, OpenAPI security | Seguridad transversal | Issuer/JWKS, resource_access y CORS | Copiar patrón a cada servicio; no compartir código monolítico sin librería común |

## Dependencias entre verticales reales

### Catálogo

- `PeliculaService` usa `PeliculaRepository`, `ActorRepository` y `DirectorRepository`.
- Catálogo no conserva relación JPA con `Descuento`; el precio de Catálogo permanece como precio base autoritativo.
- No publica eventos ni expone stock independiente.

### Usuarios

- `ClienteIdentityService` obtiene `sub`, `email`, `given_name`, `family_name` y crea/vincula `Cliente`.
- `Cliente` tiene agregado JPA a `Carrito` y `Compra`, acoplamiento que debe separarse.
- El servicio Usuarios objetivo será perfil de aplicación: vincula datos de dominio al `sub` y puede exponer datos mínimos.
- No duplicará autenticación, credenciales ni administración de roles; Keycloak permanece como IdP y fuente de roles. Usuarios debe seguir dentro de las siete verticales del C4.

### Desacoplamiento obligatorio del Carrito

- Etapa previa: `CarritoService` deja de resolver o consultar `PeliculaRepository`.
- `Cliente.agregarAlCarrito` deja de entregar una entidad JPA `Pelicula`; el contrato recibe solo un identificador y datos públicos validados por Catálogo.
- `ItemCarrito` reemplaza la asociación JPA por `peliculaId` y snapshots mínimos de presentación.
- Se introduce un adaptador/contrato `CatalogoPort` que, durante la transición, puede estar implementado contra el monolito y luego contra el HTTP de Catálogo.
- El snapshot no es fuente de verdad: REST autoritativo se usa para validar precio/stock y RabbitMQ solo mantiene una proyección cacheada.
- `CarritoService.realizarCompra` seguirá acoplado al agregado monolítico solo como compatibilidad temporal; debe migrarse a Compras en una fase posterior.

### Separación obligatoria del agregado `Cliente`

Antes de extraer cualquier servicio o habilitar RabbitMQ, el monolito debe separar `Cliente` de las relaciones JPA con `Carrito` y `Compra`. La fase preparatoria conserva una transición funcional: `ClienteIdentityService` puede seguir resolviendo/vinculando el perfil local por `sub`, pero el agregado de Carrito y la compra ya no deben depender de una entidad `Cliente` que cascade entre dominios. Carrito y Compras conservan el identificador estable (`sub`/`keycloakSubject`) y, cuando se requiera, un snapshot mínimo propio. La propiedad y migración del perfil quedan en Usuarios; no se duplica autenticación ni administración de roles.

Esta separación y el desacoplamiento de `PeliculaRepository` son precondiciones conjuntas para la extracción de Catálogo, la extracción de Carrito y la activación del broker. El roadmap debe completar ambas dentro del monolito, con pruebas, antes de avanzar a esas fases.

### Compras y stock

- `Carrito.generarCompra` valida stock, reduce entidades `Pelicula`, crea detalles y vacía el carrito dentro del monolito; esto es la implementación actual y debe descomponerse.
- `Compra` apunta a `Cliente`; `DetalleCompra` apunta a `Pelicula`; Compras no tiene API, MongoDB ni persistencia propia actualmente.
- Compras deberá obtener el carrito y validar precio/stock autoritativos por REST; resolver descuentos según el contrato pendiente; pedir una reserva atómica a Catálogo; persistir la compra intermedia en MongoDB; y confirmar la reserva antes de establecer el estado de compra confirmado.
- Catálogo será propietario de stock y, si se aprueba la extensión de reserva temporal al C4, de sus estados de reserva, vencimiento, confirmación y liberación. Compras no leerá ni escribirá tablas JPA de Catálogo y no conocerá la entidad `Pelicula`.
- Si MongoDB falla tras reservar, Compras solicita liberación idempotente y reconcilia resultados ambiguos. Si falla la confirmación de Catálogo tras guardar la compra intermedia, no se publica el evento ni se muestra éxito; se consulta/reintenta el estado. Si Catálogo ya confirmó pero falla la finalización en MongoDB, no se libera stock confirmado: se reconcilia la transición y el Outbox por la clave idempotente.
- `compras.compra.realizada` se registra/publica solo al pasar la compra a confirmada, junto con su Outbox en la misma transacción de MongoDB. El contrato de evento limita los datos personales al consumidor Notificaciones.
- El snapshot de cada ítem en la compra perteneciente a Compras debe contener título/precio/cantidad necesarios al historial, no relaciones JPA.
- El C4 actualmente representa validación/descuento síncrono de stock, no el protocolo de reserva/TTL/compensación; este último permanece como extensión de diseño pendiente.

### Descuentos

- `Descuento` está asociado a `Pelicula` mediante JPA en el monolito.
- En el diseño objetivo, Descuentos tendrá su propia base y resolverá vigencia por API/evento según decisión pendiente.
- No conservará relaciones JPA directas con `Pelicula`; se referenciará por `peliculaId` si el descuento es por producto.
- El cálculo actual usa monto fijo asociado a una película; porcentaje, alcance global/acumulabilidad siguen pendientes de aprobación.

### Ratings

- Ratings mantiene persistencia propia, con voto único e inmutable por `sub` y `peliculaId`, y referencias externas sin entidad JPA ni llave foránea entre bases.
- Al confirmar un rating se persiste un Outbox local que publica `ratings.rating.creado`; su payload solo contiene `ratingId`, `peliculaId` y estrellas, nunca comentario ni datos del usuario.
- Catálogo consume en `catalogo.rating.promedio.q`, deduplica por `eventId` y `ratingId`, y actualiza promedio/cantidad de forma transaccional. Eventos de modificación/eliminación no están en este contrato.

### Notificaciones

- Notificaciones consume únicamente `compras.compra.realizada` en su cola durable, con ACK manual, reintentos TTL 5s/30s, límite de tres intentos y DLQ independiente.
- El consumidor deduplica por `eventId` y `compraId`, envía el comprobante por SMTP/Mailpit y registra la entrega. El correo contiene datos personales limitados al propósito de notificación.
- Un fallo después de que SMTP acepta el correo pero antes de confirmar la persistencia local puede ocasionar un envío duplicado; no se promete exactly-once externo. WhatsApp sigue fuera de alcance.

### Seguridad

- **Implementado parcialmente en el monolito:** SPA OIDC con Keycloak; el backend opera como Resource Server stateless y valida JWT mediante issuer/JWKS. `KeycloakGrantedAuthoritiesConverter` lee `resource_access[almacen-frontend].roles`, que se comparan con authorities de permisos requeridas por las rutas. `ClienteIdentityService` deriva el usuario local desde `sub` y lo aísla por identidad.
- **Diseño:** cada servicio validará el JWT y autorizará operaciones con el mínimo permiso necesario; las consultas de compra se aislarán por `sub`.
- **Pendiente:** la integración actual no configura ni define credenciales/scopes servicio-a-servicio. Debe decidirse cómo Compras autoriza sus llamadas internas a Catálogo para reservar, confirmar o liberar stock (propagación del JWT del usuario con audiencia/permisos adecuados o identidad de servicio). No se debe inferir que el rol del cliente permita operaciones internas ni registrar como vigente una opción aún no aprobada.

## Entidades compartidas que deben eliminarse

| Referencia compartida actual | Problema | Reemplazo |
|---|---|---|
| `ItemCarrito -> Pelicula` | acoplamiento JPA directo | `peliculaId` y snapshot precio/título/disponible |
| `DetalleCompra -> Pelicula` | historia rompe si cambia catálogo | snapshot documental por ítem |
| `Compra -> Cliente` | acoplamiento JPA entre compras y usuarios | `keycloakSubject`/`clienteId` y snapshot mínimo |
| `Pelicula -> Descuento` | ownership cruzado | evento/consulta de Descuentos; datos vigentes en Catálogo solo si se aprueba cache |
| `Cliente -> Carrito -> Compra` | agregado de varios dominios | bases separadas y correlación por `clienteId`/`subject` |

## Dependencias de persistencia a eliminar

- Retirar `PeliculaRepository` de Carrito y Compras.
- Retirar `CompraRepository` de Carrito.
- Retirar `ClienteRepository` de cualquier servicio que no implemente Usuarios.
- Eliminar relaciones JPA transversales entre servicios.
- Eliminar `@OneToMany`, `@ManyToOne` y cascadas que atraviesen Carrito/Compra/Catálogo/Usuarios.
