# Plan de migración incremental

## Estado

- **Implementado y validado localmente:** desacoplamiento y extracción de Catálogo, Carrito, Compras, Usuarios, Descuentos, Ratings y Notificaciones; gateway de compatibilidad; imágenes Docker y orquestación Compose.
- **Verificado:** build de las nueve imágenes, stack Compose completo healthy, smoke checks públicos y ocho suites Maven sin fallos.
- **Pendiente:** decisiones de arquitectura que siguen marcadas como borrador, ejecución manual del recorrido E2E autenticado, y preparación/validación de despliegue productivo. No se incluyen MCP ni automatización externa.

## Roadmap de migración (referencia)

1. **Desacoplamiento previo dentro del monolito:** retirar de `CarritoService` la dependencia directa de `PeliculaRepository`/entidades JPA de Película y separar el agregado JPA `Cliente` de Carrito y Compra. Ambas tareas son precondición de extracción y de activar RabbitMQ.
2. **Extracción de Catálogo:** trasladar catálogo, actores/directores y stock después de que el adaptador del carrito tenga una fuente válida.
3. **Extracción de Carrito:** separar carrito e ítems y conservar las rutas HTTP actuales mediante compatibilidad/proxy.
4. **Integración RabbitMQ Catálogo → Carrito:** implementar la proyección local solo después de Catálogo y Carrito extraídos.
5. **Extracción de Compras:** mover confirmación e historial a MongoDB manteniendo `/carrito/comprar` como alias temporal.
6. **Diseño e implementación del flujo distribuido:** cerrar stock, descuentos, persistencia, vaciado, evento e idempotencia.
7. **Usuarios, Descuentos, Ratings y Notificaciones:** extraer dominios después de estabilizar el núcleo compra/carrito.
8. **Infraestructura, pruebas integrales y MCP:** completar Compose, observabilidad, CI, pruebas E2E y automatización cuando las verticales estén disponibles.

Este orden es una propuesta técnica pendiente de aprobación. Dentro de ella, el desacoplamiento de Película y la separación de `Cliente` son puertas previas para extraer Catálogo, extraer Carrito o activar RabbitMQ, con el fin de conservar fuentes válidas de precio/stock e identidad estable y evitar el agregado JPA transversal. RabbitMQ no reemplaza REST para decisiones autoritativas.

## Fase 0 — Preservar y congelar contratos

### Archivos nuevos/modificados

- Crear los documentos de migración, sin tocar código.
- Añadir pruebas de contratos sobre las rutas existentes.
- Mantener sin cambios: `infra/keycloak/realm-export.json`, `SecurityConfiguration`, `KeycloakGrantedAuthoritiesConverter`, `application*.properties`, `docker-compose.yml` y frontend Keycloak salvo correcciones explícitas.

### Riesgos actuales

- Los cambios pendientes de Keycloak no están en commit limpio; no ejecutar reset/clean/checkout.
- El realm exportado puede diferir del Keycloak activo.
- No hay aud confirmada ni `prod` completo.
- `PeliculaController` GET de actores/directores requiere autenticación mientras frontend no siempre envía token.

### Criterios

- `mvn test` pasa.
- `npm run build` pasa.
- Todas las rutas actuales siguen respondiendo.

## Fase 0A — Desacoplamiento preparatorio propuesto

Antes de mover Catálogo, el monolito debe dejar de tratar entidades JPA de Película como objetos internos del Carrito.

### Cambios de diseño documentados

- `CarritoService` deja de declarar o invocar `PeliculaRepository`.
- `ItemCarrito` deja de apuntar a una entidad JPA `Pelicula` y pasa a almacenar `peliculaId` más un snapshot mínimo.
- Se define un adaptador `CatalogoPort`/contrato HTTP interno con operaciones de consulta por ID y validación autoritativa de precio/stock.
- El adaptador puede apuntar al monolito durante la transición y redirigirse después a `catalogo-service`; el Carrito no conoce cómo está implementada internamente la fuente.
- `CatalogoPort` debe entregar DTOs independientes: `peliculaId`, título, precio actual, stock disponible, activo e imagen opcional.
- Los snapshots de Carrito conservan título, precio visible y datos mínimos necesarios para renderizar; no se consideran fuente de verdad de precio ni stock.

### Compatibilidad transitoria

- Se mantiene `/peliculas/{id}` como ruta existente o se agrega temporalmente un endpoint interno equivalente.
- El cliente puede fallar de forma controlada si Catálogo no está disponible; no debe aceptar un pedido basándose solo en un snapshot obsoleto para operaciones críticas.
- Las rutas `/carrito/**` y el frontend no cambian durante esta fase.
- Los tests de contrato deben demostrar que Carrito puede resolver una película sin usar `PeliculaRepository` ni clases JPA de Catálogo.

### Separación del agregado Cliente

- Antes de extraer Catálogo, Carrito o Compras, quitar las relaciones JPA/cascadas que convierten `Cliente` en agregado de Carrito y Compra.
- Mantener temporalmente `ClienteIdentityService` como adaptador del monolito para crear/vincular el perfil por `sub`; Carrito y Compras pasan a usar identificadores estables (`sub`/`keycloakSubject`) y snapshots propios, no una entidad `Cliente` compartida.
- El perfil de aplicación queda bajo ownership de Usuarios. Keycloak conserva login, credenciales y roles; esta etapa no cambia el realm ni la configuración vigente.
- Validar que el carrito y el historial sigan aislados por `sub` y que la migración de las relaciones/datos no pierda compras o carritos existentes.

En esta propuesta, las dos tareas de desacoplamiento —Película y Cliente— son precondiciones y deben tener pruebas verdes antes de extraer Catálogo, extraer Carrito o habilitar RabbitMQ.

## Fase 1 — Extracción de Catálogo

### Elementos que pasan a `catalogo-service`

**Entidades:** `Pelicula`, `Actor`, `Director` y relaciones de catálogo. `Pelicula` sale sin `Descuento` JPA.

**Repositorios:** `PeliculaRepository`, `ActorRepository`, `DirectorRepository`.

**Servicios:** `PeliculaService`, `IPeliculaService`; factorizar desde ellos un `StockManager` nuevo.

**Controladores:** `PeliculaController`; actor/director pueden continuar dentro del mismo service o separarse si se aprueba.

**DTO:** `PeliculaDTO`, `ActorDTO`, `DirectorDTO`, `Formato`, `Genero`.

**Validaciones:** todas las validaciones de `Pelicula.validarDatos`, texto obligatorio, actores/directores mínimos, precio positivo y stock no negativo.

**Tests:** trasladar tests de entidad/servicio/repositorio/controlador correspondientes y conservar pruebas de seguridad.

### Archivos que dejan el monolito

- `PeliculaController.java`, `PeliculaService.java`, `IPeliculaService.java`.
- `Pelicula.java`, `Actor.java`, `Director.java`, excepciones específicas.
- Los tres repositorios y los DTO del catálogo.
- Tests asociados.

### Dependencias que desaparecen

- Carrito deja de usar `PeliculaRepository`.
- Compra deja de usar `Pelicula` JPA directamente.
- `Pelicula` deja de depender JPA de `Descuento`.

### Endpoints conservados

- `GET /peliculas?page=`.
- `GET /peliculas/{id}`.
- `POST /peliculas`, `PUT /peliculas/{id}`, `DELETE /peliculas/{id}`.
- Rutas actuales de actores/directores.

### Endpoints diseñados

- `GET /peliculas/buscar`.
- `PATCH /peliculas/{id}/stock`.
- Contrato de consulta de stock/precio usado por Compras/Carrito.

Ambos son **diseñados no implementados** y requieren aprobación.

### Estrangulamiento

Durante el arranque, el proxy/ruteo actual debe enviar `/peliculas/**` a Catálogo. El monolito conserva temporalmente una implementación legacy detrás del flag, pero el frontend no cambia URLs. Primero pasan las rutas públicas; luego ABM y auxiliares.

### Prueba de salida

- 119 tests previos más pruebas nuevas; no bajar cobertura acordada.
- Build frontend.
- Alta/listado/detalle/edición/eliminación con JWT real.
- Actores/directores autenticados correctamente.

## Fase 2 — Extracción de Carrito

### Elementos

**Entidades:** `Carrito`, `ItemCarrito`.

**Repositorios:** `CarritoRepository`, `ItemCarritoRepository`.

**Servicios/controladores:** `CarritoService` e `ICarritoService` sin compra; `CarritoController` separado entre carrito y compra.

**DTO:** `CarritoDTO`, `ItemCarritoDTO`; `ClienteDTO` solo como resumen temporal.

**Usuario:** el JWT `sub` no se convierte por llamada libre: el controller valida el claim y usa una clave estable `clienteId` o `subject`.

### Eliminación de dependencia de Película

No persistir `Pelicula` ni `pelicula_id` con llave foránea entre bases. Guardar `peliculaId`, título, precioUnitarioSnapshot, disponible e imagen opcional para presentarlo al usuario.

### Responsabilidad de cada canal

- **REST:** operaciones autoritativas que requieren validar que una película existe y obtener precio/stock vigentes. Al agregar al carrito, confirmar compra y antes de reservar/descontar se usa REST o una integración autorizada equivalente.
- **RabbitMQ:** propaga cambios de Catálogo y mantiene proyecciones locales para lectura/visualización.
- La proyección de Carrito **no es fuente de verdad de precio ni stock**. Sirve para renderizar y acelerar lecturas; toda validación crítica reconsulta Catálogo o usa una reserva confirmada por Catálogo.

### Inicialización y reconstrucción

- Catálogo ofrece o diseña un mecanismo de recuperación/snapshot inicial para cada película activa.
- Al arrancar, Carrito puede poblar la proyección desde una carga inicial y luego consumir eventos de diferencia.
- Ante pérdida o reinicio de la proyección, se ejecuta reconstrucción completa desde Catálogo; no se aceptan cambios críticos hasta completar la reconstrucción o hasta que se confirme por REST.
- Los eventos posteriores pueden indexarse por `catalogVersion` o una clave comparable aprobada.

### Eventos separados

- `catalogo.pelicula.actualizada` contiene datos de presentación e identidad de película: título, activo, imágenes y metadatos; puede incluir precio solo si el contrato aprobado lo requiere para caché, nunca como autoridad.
- `catalogo.stock.actualizado` contiene película, stock disponible, versión y motivo; no contiene datos JPA ni actores/directores.
- Los dos eventos son duplicables y pueden llegar fuera de orden; el consumidor compara versión/marca temporal antes de aplicar.
- Se ignoran `eventId` repetidos y eventos con versión anterior o igual. Si falta continuidad de versión, se puede disparar reconciliación desde REST/snapshot.

La opción REST+proyección debe aprobarse. El borrador de eventos no la convierte en implementación.

### Proyección local propuesta

```text
MovieProjection:
- peliculaId
- titulo
- imagenChica
- activo
- precioCache
- stockCache
- catalogVersion
- updatedAt
```

`precioCache` y `stockCache` son datos de pantalla y validación preliminar. No reemplazan la consulta autoritativa para operaciones críticas.

### Endpoints conservados

- `/carrito`, `/carrito/agregar/{idPelicula}`, `/carrito/items/{idItemCarrito}`, `/carrito/cantidad`, `/carrito/total`.

`/carrito/comprar` permanece como alias solo hasta que Compras esté listo.

## Fase 3 — Integración RabbitMQ Catálogo → Carrito

- Implementar el exchange `almacen.eventos` solo después de aprobar su topología propuesta.
- Publicar `catalogo.pelicula.actualizada` para cambios de catálogo y `catalogo.stock.actualizado` para cambios de stock.
- Mantener una cola durable de proyección de Carrito y una DLQ propuesta.
- Inicializar la proyección desde Catálogo y consumir eventos posteriores.
- Aplicar idempotencia por `eventId`, ignorar versiones desactualizadas y reconciliar ante huecos.
- No permitir que el Carrito use la proyección como fuente autoritativa de precio/stock.

## Fase 4 — Compras

### Elementos

Mover `Compra`, `DetalleCompra` y el caso de confirmación a `compras-service`. La entidad JPA se reemplaza por documentos MongoDB.

### Documento agregado propuesto

- `id`, `fecha`, `keycloakSubject`, `clienteId` opcional.
- Snapshot cliente: nombre, apellido, email.
- Ítems: `peliculaId`, título, formato, cantidad, precioUnitario histórico, descuentoUnitario, subtotal.
- `descuentoAplicado`, `total`, `estado`, `idempotencyKey` e intentos opcionales.

Esto evita que el historial dependa de Catálogo, Usuarios o cambios posteriores de Película.

### Operaciones del flujo distribuido

El siguiente flujo es una **propuesta técnica en borrador**, no una funcionalidad implementada ni una decisión aprobada. El C4 describe llamadas REST síncronas y descuento de stock con control de concurrencia, pero no define reserva temporal, TTL, estados ni compensaciones. Este flujo amplía el C4 y requiere validación; debe respetar el contrato de eventos cerrado.

1. Compras valida el JWT recibido y obtiene `sub`; persiste o recupera en MongoDB un registro de checkout con clave idempotente única por solicitante antes de llamar a otros servicios. Si no puede registrar el checkout, no llama a Catálogo. Repetir la misma clave devuelve/reanuda el mismo checkout.
2. Compras obtiene los ítems vigentes del Carrito por REST y consulta Catálogo para validar película activa, precio actual y disponibilidad. La proyección de Carrito y sus precios cacheados no son autoritativos.
3. Compras resuelve descuentos vigentes mediante la integración aún pendiente y calcula los snapshots/importes de la compra.
4. Compras solicita a Catálogo una reserva atómica de todas las unidades con el identificador idempotente del checkout. Catálogo es el único dueño de stock, valida disponibilidad/concurrencia y asigna el vencimiento; la duración del TTL queda pendiente. Una consulta no reserva stock.
5. Compras persiste el agregado con snapshots y estado `PENDING_STOCK_CONFIRMATION` en MongoDB.
6. Si la escritura de la compra falla después de reservar, Compras solicita a Catálogo liberar la reserva idempotentemente. Si no obtiene respuesta concluyente, conserva el checkout para reintento/reconciliación; no considera la liberación exitosa por un timeout y el TTL aprobado actúa como salvaguarda.
7. Una vez persistida la compra intermedia, Compras solicita a Catálogo confirmar la reserva. Catálogo confirma idempotentemente solo una reserva todavía válida y transforma las unidades reservadas en descuento definitivo.
8. Si la confirmación de Catálogo tiene resultado ambiguo, Compras consulta/reintenta el estado usando el mismo identificador; no libera a ciegas. Si Catálogo confirma definitivamente que expiró/fue liberada/rechazada, Compras marca el checkout como fallido/expirado, no expone éxito y no crea evento de compra.
9. Tras confirmación de Catálogo, Compras cambia el estado a `CONFIRMED` y guarda la entrada `compras.compra.realizada` en Outbox en la misma transacción de MongoDB. El evento solo es elegible para publicación cuando el estado confirmado y el Outbox están persistidos; no se emite para compras pendientes, fallidas o expiradas.
10. Compras vacía el carrito mediante operación idempotente y devuelve el resultado. Si la limpieza falla después de confirmar compra y stock, no revierte la compra ni libera stock: reintenta/reconcilia la limpieza y una repetición del checkout devuelve la compra existente.

### Operación atómica y alternativas de reserva

**Responsable propuesto:** Catálogo es el único propietario de stock y, si se aprueba la extensión temporal al C4, expone operaciones propias de consulta, reserva, confirmación, liberación y consulta del estado de una reserva.

#### Operación propuesta

- `POST /stock/reservas` recibe una clave idempotente/`checkoutId` y `items[{peliculaId,cantidad}]`. Catálogo, no Compras, determina el vencimiento; no se fija el valor de TTL en este documento.
- Catálogo valida todas las películas y cantidades, aplica `@Version` o bloqueo apropiado y crea una reserva única dentro de una transacción local.
- La reserva es idempotente por `checkoutId` y nunca se duplica ante reintentos.
- `POST /stock/reservas/{checkoutId}/confirmar` transforma la reserva en descuento definitivo.
- `POST /stock/reservas/{checkoutId}/liberar` devuelve las unidades, también idempotentemente.
- Compras puede consultar el estado por `checkoutId` para resolver respuestas ambiguas; Catálogo rechaza confirmar una reserva vencida/liberada y no permite liberar una ya confirmada.
- Un proceso o tarea programada expira reservas vencidas. El TTL exacto y el mecanismo de expiración son pendientes de aprobación; no se deducen del C4.

#### Alternativas comparadas

- **Descuento directo al confirmar:** sencillo, pero puede persistirse stock restante de forma inconsistente si Compras falla después del descuento y no existe compensación barata.
- **Reserva temporal + confirmación:** propuesta recomendada en este borrador para el alcance académico; evita sobreventa durante la compra y contiene fallos mediante TTL y liberación. Es una extensión del C4 y requiere aprobación. Requiere estados y reconciliación simple, no una Saga compleja.
- **Reserva persistida sin expiración:** fácil de modelar pero bloquea unidades indefinidamente ante crashes.
- **Saga completa con orquestador multi-paso:** mayor complejidad operativa y no necesaria mientras el descuento crítico permanezca dentro de una operación transaccional de Catálogo y Compras maneje poco estado compensable.

No debe confundirse consultar stock con reservarlo. `/peliculas/{id}` o una consulta de stock solo informa disponibilidad; la reserva se realiza mediante el contrato atómico dedicado.

### Recuperación ante fallos parciales

- El checkout con clave idempotente registra su estado y efectos completados antes de operar con Catálogo; reintentos reutilizan el mismo identificador.
- Si falla la reserva, no se confirma ni persiste una compra y no se vacía el carrito.
- Si falla la persistencia de la compra intermedia después de reservar, Compras solicita liberar idempotentemente. Ante timeout, no supone que la liberación ocurrió: reintenta/consulta y deja el TTL de Catálogo como salvaguarda.
- Si la confirmación de Catálogo es ambigua, mantener `PENDING_STOCK_CONFIRMATION` y consultar/reintentar con la misma clave; no liberar a ciegas ni exponer éxito.
- Si Catálogo confirma stock y luego falla la escritura de `CONFIRMED`/Outbox, no liberar stock confirmado. Un reconciliador consulta el estado de Catálogo y completa esa transición MongoDB de forma idempotente.
- Si Catálogo rechaza definitivamente porque la reserva expiró o fue liberada, marcar el checkout fallido/expirado, sin evento; liberar solo si Catálogo informa que la reserva permanece activa.
- Si falla el vaciado del carrito después de confirmar compra y stock, conservar ambos confirmados, repetir la limpieza y evitar una segunda compra con la misma clave.
- Si RabbitMQ no responde, Outbox conserva el evento pendiente para reintento. El publisher confirm indica aceptación del broker, no procesamiento del consumidor; Notificaciones deduplica por `eventId`/`compraId`.
- Si la reserva expira antes de confirmarse, Catálogo libera unidades; Compras reconcilia el estado local sin emitir `compras.compra.realizada`.
- La notificación puede reintentarse sin alterar el historial de compra.

**Consistencia Outbox vs AFTER_COMMIT:** se recomienda Outbox como diseño objetivo. AFTER_COMMIT reduce código inicial, pero no garantiza entrega si el proceso cae en la ventana entre el commit y la publicación. El outbox elimina esa ventana lógica aunque el broker pueda seguir perdiendo mensajes si no están confirmados correctamente, se pierde su persistencia o el operador no corrige fallos.

Compra y Outbox deben guardarse de forma consistente. Si son colecciones separadas, su atomicidad requiere una configuración de MongoDB compatible con transacciones, como un replica set; en Docker Compose implicaría iniciar/configurar el replica set y esperar su disponibilidad antes de Compras. Esto es requisito de despliegue diseñado, no configuración actual.

No existe esta distribución en el estado actual. No se implementa hasta aprobar el protocolo de reserva, expiración, compensación y outbox.

### Identidad y permisos en llamadas internas

- **Integración actual:** la SPA usa Keycloak OIDC en realm `almacen-peliculas`, cliente `almacen-frontend`, `check-sso` y PKCE S256. El monolito valida bearer JWT como Resource Server stateless mediante issuer/JWKS y convierte los roles de `resource_access[almacen-frontend].roles` a authorities de permisos. `ClienteIdentityService` vincula el perfil local con `sub`.
- En el diseño objetivo, Compras conserva el `sub` del solicitante al llamar a Carrito y para aislar el historial; cada servicio valida tokens y autoriza sus propios endpoints.
- La autenticación de Compras→Catálogo para reservar/confirmar/liberar no está definida por el C4 ni por la configuración actual. Propagar un JWT de usuario con audiencia/permisos adecuados y usar una identidad de servicio son alternativas pendientes. No se presuponen scopes o credenciales de servicio ya configurados; la política debe distinguir permisos del usuario y permiso técnico de operar reservas.

### Endpoints objetivo

- Mantener temporalmente `POST /carrito/comprar` como compatibilidad.
- Diseñar `POST /compras` y `GET /compras/{id}` / `GET /compras?clienteId=` por confirmación del C4.
- El frontend debe migrar al alias nuevo sin perder el antiguo hasta completar el rollout.

## Fase 5 — Usuarios

- Mantener `ClienteIdentityService` como adaptador mínimo durante la transición.
- Extraer a `usuarios-service` el perfil de aplicación vinculado a `sub`: nombre, apellido, email verificado disponible y referencias funcionales.
- No duplicar credenciales, contraseña, SSO, grupos ni administración de roles: Keycloak sigue siendo identidad y fuente de autenticación/autorización.
- Mantener separación por usuario usando `sub` como clave estable y evitar resolverlo únicamente por email.

## Fase 6 — Descuentos, Ratings y Notificaciones

- **Descuentos (primera parte implementada):** extraer el modelo de monto fijo por película con vigencia temporal a `descuentos-service`, publicar la API administrativa/de consulta y aplicar los descuentos consultados por REST durante el checkout. Las decisiones de porcentaje, alcance global y acumulación siguen pendientes.
- **Ratings (segunda parte implementada):** servicio independiente con voto único inmutable por `sub`/película, consulta de ratings y Outbox de `ratings.rating.creado`; Catálogo consume el evento idempotentemente y actualiza promedio/cantidad. Cambios o eliminaciones de rating requieren contratos adicionales.
- **Notificaciones (segunda parte implementada):** consumidor de `compras.compra.realizada` con reintentos, DLQ y registro idempotente por compra; envía comprobante por SMTP (Mailpit local). WhatsApp queda futuro. La entrega de email puede ser ambigua si SMTP acepta el mensaje y el proceso cae antes de guardar el registro; no se garantiza exactly-once externo.

## Fase 7 — Infraestructura, pruebas integrales y MCP

- **Infraestructura/orquestación implementada:** Compose construye y orquesta frontend, gateway, los siete servicios, Keycloak, RabbitMQ, MongoDB con replica set `rs0` y Mailpit. Usa red común, volúmenes separados, secretos locales vía `.env` y dependencias ordenadas mediante health checks.
- **Gateway implementado:** las rutas del frontend para Catálogo, Carrito, Compras, Usuarios, Descuentos y Ratings se mantienen en el puerto 8080; se preservan `/carrito/**` y `/carrito/comprar`, con propagación del Bearer JWT y CORS desde el origen SPA.
- **Dockerización implementada:** Dockerfiles multi-stage para gateway, cada servicio y frontend; health checks de aplicación limitados a `/actuator/health`.
- **Pruebas/documentación:** `docs/GUIA_DESPLIEGUE_Y_PRUEBAS.md` documenta arranque, credenciales descartables, smoke checks y recorrido E2E. `scripts/smoke-compose.ps1` valida salud, gateway, OIDC, catálogo público y, opcionalmente, rutas protegidas con un token.
- **Validación ejecutada:** `docker compose config --quiet` y build multi-stage de las nueve imágenes terminaron correctamente; el stack completo llegó a healthy y `scripts/smoke-compose.ps1` respondió HTTP 200 para health del gateway, catálogo público, OIDC, frontend y Mailpit. Las ocho suites Maven pasaron: monolito 10, Ratings 5, Notificaciones 5, Catálogo 69, Carrito 22, Compras 6, Usuarios 7 y Descuentos 6 tests, sin fallos.
- El recorrido E2E autenticado con compra/descuento/correo/rating se documenta para ejecución manual; el smoke automatizado no crea usuarios ni datos de negocio.
- MCP, automatización externa y despliegue productivo siguen fuera de esta fase local; requieren decisiones y secretos específicos del entorno.

## Eliminación gradual del monolito

- Cada vertical se retira detrás de feature flags/routing, no por borrado masivo.
- En cada fase se ejecuta la suite monolítica y la nueva suite.
- El monolito deja de escribir tablas privadas una vez que el tráfico se dirige al servicio nuevo.
- Tras periodos de observación sin divergencia, se elimina el endpoint legacy y el código JPA retirado.

## Pruebas por extracción

- Pruebas unitarias del dominio movido.
- Pruebas Web MVC de cada endpoint conservado.
- Pruebas de seguridad con JWT y roles reales.
- Pruebas de persistencia contra H2 por servicio y MongoDB en Compras.
- Pruebas de mensajería solo después de implementar RabbitMQ.
- Pruebas E2E frontend/backend para catálogo, detalle, carrito y compra.

## Riesgos

- Sobreventa al separar stock y compra: resolver con versión/bloqueo antes de concurrencia.
- Compra parcialmente aplicada si falla descuento, persistencia o vaciado del carrito.
- Duplicación de notificaciones o compras por reintentos.
- Inconsistencia temporal de catálogo en carrito/proyección.
- Cambios de Keycloak incongruentes con el realm activo.
- Migración de H2 compartida sin script o ownership histórico.
- Reserva confirmada en Catálogo con transición local pendiente por caída de MongoDB; requiere reconciliación y no liberación automática de stock confirmado.
- Autorización interna Compras→Catálogo no definida; no habilitar operaciones de stock con los permisos de cliente sin una decisión explícita.
