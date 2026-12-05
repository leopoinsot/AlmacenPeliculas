# Decisiones de arquitectura

## Estado de las decisiones

- **Confirmado por código/C4:** monolito Spring Boot, SPA React, integración parcial Keycloak, siete verticales objetivo y MongoDB como destino documental de Compras.
- **Confirmado como diseño propuesto:** separación por propietario de datos, REST autoritativo, eventos para proyecciones y migración progresiva con rutas compatibles.
- **Pendiente de aprobación del profesor:** flujo de reserva/confirmación/compensación y TTL, autenticación servicio-a-servicio, orden final de desacoplamiento previo (incluida la separación del agregado `Cliente`), modelo de descuentos, topología final de RabbitMQ, Java objetivo y alcance independiente de Usuarios.

Ninguna decisión marcada como destino implica que el componente esté implementado en el repositorio.

## AD-01 — Organización del repositorio

**Decisión propuesta:** repositorio único con aplicaciones Maven independientes.

**Estado:** diseñada.

**Justificación:** permite migración incremental, CI visible por vertical, una sola versión de Compose/frontend/Keycloak y despliegue independiente mediante Docker. Agregar Maven multi-module puede hacerse después si comparten build/quality, pero no es obligatorio.

**Consecuencia:** el monolito conserva su `pom.xml` hasta que sus verticales estén extraídas.

## AD-02 — Desacoplamiento previo y despliegue de Catálogo

**Decisión propuesta:** antes de extraer cualquier servicio o habilitar RabbitMQ, desacoplar `CarritoService` de `PeliculaRepository`/entidades JPA de Película y separar dentro del monolito el agregado JPA `Cliente` de Carrito y Compra. Luego extraer Catálogo.

**Estado:** propuesta lista para aprobación; este orden no se presenta como decisión aprobada.

**Justificación:** Catálogo tiene límites claros, tests y persistencia JPA. Sin embargo, extraerlo primero dejaría al Carrito sin fuente válida si no se incorpora antes un `CatalogoPort`/adaptador, y extraer verticales antes de separar `Cliente` mantendría un agregado JPA transversal. La etapa preparatoria conserva compatibilidad con el monolito y evita ambos acoplamientos.

## AD-03 — Ownership de persistencia y MongoDB

**Decisión confirmada por C4, pendiente de implementación:** una base privada por vertical. Compras usa MongoDB como base documental objetivo.

**Estado:** la persistencia separada está diseñada; el repositorio actual conserva H2/JPA compartida y Compras no tiene MongoDB.

**Consecuencias:** retirar relaciones JPA cruzadas, mover datos y snapshots y evitar objetos JPA compartidos. El documento Compra debe preservar snapshots históricos sin referencias JPA a Catálogo/Usuarios/Carrito.

Esta decisión reemplaza la decisión separada anterior AD-09; no debe existir otra especificación contradictoria de Compras.

## AD-04 — Responsabilidad de Usuarios

**Decisión propuesta:** `usuarios-service` será el perfil de aplicación vinculado al `sub` de Keycloak.

**Estado:** pendiente aprobar forma de despliegue/persistencia.

**Responsabilidad:** nombre/apellido/email mínimo y datos de perfil requeridos por compras o administración. Keycloak conservará autenticación, credenciales y administración de roles; Usuarios no implementará login ni duplicará roles.

**Alternativas:**

- Servicio independiente con H2/JPA y API propia, dentro de las siete verticales del C4.
- Perfil mínimo temporal dentro del adaptador monolítico hasta extraerlo después del núcleo de compra.

Ambas opciones deben usar `sub` como identidad estable y no resolver la identidad solo por email.

## AD-05 — Integración Catálogo–Carrito

**Decisión propuesta:** combinar REST para validación crítica y una proyección local ECST para lectura y resiliencia.

**Estado:** pendiente.

**Responsabilidades:** REST valida y reconsulta precio/stock para operaciones críticas; RabbitMQ propaga cambios de película y stock para reconstruir/actualizar la proyección. La proyección no autoriza operaciones ni sustituye Catálogo.

**Razones:** el C4 solicita REST síncrono; el patrón ECST reduce acoplamiento en consultas. No se implementará arbitrariamente sin aprobar:

- fuente fuerte de precio/stock,
- política de datos stale,
- invalidación inicial de proyección,
- comportamiento ante Catálogo no disponible.

## AD-06 — Estrategia de stock y reserva

**Propuesta técnica en borrador, no aprobada:** reserva temporal atómica gestionada exclusivamente por Catálogo. El C4 solo define validación/descuento síncrono con control de concurrencia; el ciclo temporal de reserva es una extensión que requiere confirmación.

**Estado:** diseñada, no implementada. El monolito actual no tiene `@Version` ni operación dedicada y puede sobreventa.

Catálogo debe validar y actualizar stock dentro de una única transacción local. Se recomienda `@Version` o bloqueo pesimista adecuado al volumen académico. Compras solicita la reserva del conjunto por una clave idempotente; Catálogo asigna el vencimiento y luego confirma o libera idempotentemente la reserva. El TTL y la reconciliación siguen pendientes. No se debe liberar una reserva si su estado ya es confirmado.

**Alternativas consideradas:** descuento directo al confirmar (simple pero compensa fallos), reserva persistida sin expiración (riesgo de bloqueo permanente), y Saga completa (complejidad innecesaria). El TTL/reconciliación del trabajador de expiración requiere aprobación del profesor.

## AD-07 — Descuentos

**Decisión propuesta:** el primer alcance implementado usa un monto fijo por película, con fecha de inicio/fin y publicación administrada por `descuentos-service`; Compras consulta los descuentos vigentes por REST y guarda los importes resultantes en el snapshot de compra.

**Estado:** primera parte implementada por requerimiento de la Fase 6; esto no aprueba las alternativas restantes. El monto se representa con precisión decimal de hasta dos posiciones, se limita al precio base de la película y se convierte a unidades menores en Compras. Si hay más de un descuento vigente para una película, la consulta falla en vez de acumularlos o elegir uno arbitrariamente.

**Pendiente de decisión:** descuentos porcentuales, alcance global, acumulabilidad y cualquier política adicional de prioridad o redondeo distinta de la aplicada en la primera parte.

## AD-08 — Persistencia de Compras y consistencia de eventos

**Decisión confirmada por el C4 como destino, pendiente de implementación:** Compras persiste su agregado e historial en MongoDB. El orden del checkout y sus estados se definen en AD-16; este registro no establece una secuencia alternativa.

**Estado:** el flujo distribuido y Outbox son propuestas técnicas, no implementadas ni aprobadas.

**Restricciones:** MongoDB y Catálogo no comparten una transacción. No hay rollback automático entre servicios. La propuesta requiere:

- Persistir primero la compra en estado intermedio tras obtener una reserva válida.
- Marcar la compra `CONFIRMED` solo después de que Catálogo confirme la reserva.
- Escribir el Outbox junto con esa transición de estado en MongoDB; `compras.compra.realizada` no se publica para estados intermedios o fallidos.
- Si las colecciones de compra y Outbox son distintas, usar una configuración MongoDB compatible con transacciones, como replica set.
- Mantener idempotencia y reconciliación; Outbox no implica procesamiento exactamente una vez.

## AD-16 — Flujo distribuido de compra

**Decisión propuesta:** diseñar el checkout como una secuencia idempotente y observable con MongoDB como persistencia de hechos.

**Estado:** borrador técnico pendiente de aprobación; no implementado. El C4 conserva como base las llamadas REST síncronas de Compras a Carrito, Catálogo y Descuentos y la publicación de `CompraRealizada` después de persistir. La reserva temporal descrita aquí es una extensión al C4, no algo que el diagrama ya especifique.

**Secuencia candidata, coherente con `ARQUITECTURA_OBJETIVO.md`, `PLAN_MIGRACION.md` y `CONTRATOS_EVENTOS.md`:**

1. Validar la identidad del solicitante y persistir/recuperar en MongoDB un registro de checkout con clave idempotente asociada a su `sub`, antes de llamar a otros servicios.
2. Obtener el carrito vigente por REST y consultar precio, actividad y disponibilidad autoritativos de Catálogo; resolver descuentos según su contrato todavía pendiente.
3. Reservar atómicamente el conjunto de unidades en Catálogo usando el mismo identificador idempotente. El TTL lo controla Catálogo y su valor requiere aprobación.
4. Persistir en MongoDB la compra con snapshots, clave idempotente y estado `PENDING_STOCK_CONFIRMATION`.
5. Si la escritura inicial falla, solicitar la liberación idempotente. Ante resultado ambiguo, reintentar o consultar el estado; no asumir que la compensación ocurrió. El TTL de Catálogo constituye salvaguarda, no sustituye reconciliación.
6. Solicitar a Catálogo confirmar la reserva. Si hay timeout/respuesta ambigua, consultar/reintentar con el mismo identificador. Si la reserva fue rechazada o expiró, no confirmar la compra ni publicar el evento; liberar solo si Catálogo informa que sigue reservada.
7. Una vez confirmada la reserva, cambiar la compra a `CONFIRMED` y crear su registro Outbox en una misma transacción de MongoDB.
8. Vaciar el carrito idempotentemente y devolver el resultado confirmado. Si falla la limpieza, mantener compra y stock confirmados y reintentar/reconciliar sin crear una segunda compra.
9. Publicar el evento Outbox solo para la transición confirmada; el consumidor de Notificaciones deduplica por `eventId`/`compraId`.

**Alternativas comparadas:**

- Descuento directo según el C4: menor estado, pero requiere una compensación explícita si falla Compras después del descuento.
- Reserva temporal con TTL y liberación/confirmación: propuesta recomendada en este borrador para reducir sobreventas y contener fallos sin una Saga completa; no está aprobada y no aparece completa en el C4.
- Bloqueo optimista/pesimista: mecanismo interno de Catálogo para hacer la operación atómica, no sustituye la reserva distribuida.
- Saga completa: mantiene estados parciales y compensaciones por varios servicios; se considera excesiva para el alcance académico actual.

**Fallos parciales y recuperación:**

- El registro inicial del checkout permite recuperar intentos aunque falle la escritura posterior de la compra. Si MongoDB no puede registrar el checkout, no se invoca Catálogo. Si falla la escritura de la compra tras reservar, Compras libera por clave idempotente; si Catálogo no responde, se conserva el intento para reconciliación y la reserva expira según el TTL finalmente aprobado.
- Si Catálogo confirma stock pero Compras no alcanza a persistir `CONFIRMED`/Outbox, no se libera stock confirmado. Un reconciliador consulta el estado de Catálogo y finaliza la compra y el Outbox por la misma clave.
- Si la confirmación de Catálogo falla definitivamente porque la reserva expiró o fue liberada, la compra intermedia pasa a fallida/expirada y no emite evento.
- Si falla el vaciado del carrito tras la confirmación, se reintenta de manera idempotente; no se revierte la compra.
- La compra queda visible como confirmada y `compras.compra.realizada` elegible para publicación solo después de la transición a `CONFIRMED`; los estados intermedios no generan notificación.

**Idempotencia:** clave de checkout única por usuario/operación, reserva y operaciones de confirmar/liberar idempotentes en Catálogo, transición condicional por estado en Compras y deduplicación del evento en consumidores. Los reintentos no deben multiplicar reservas ni compras.

**Outbox:** se recomienda Transactional Outbox para Compras conforme a AD-08 y al contrato de eventos. `AFTER_COMMIT` puede disparar una publicación, pero no garantiza entrega si el proceso cae entre commit y envío. Outbox reduce esa ventana mediante reintentos, pero no garantiza procesamiento exactamente una vez. Si compra y Outbox están en colecciones distintas, la atomicidad requiere una configuración de MongoDB compatible con transacciones, por ejemplo replica set; esto no está desplegado actualmente.

## AD-10 — RabbitMQ

**Decisión propuesta:** topic exchange durable `almacen.eventos`, colas durables, bindings exactos, ACK manual, reintentos limitados y DLX/DLQ para fallos permanentes.

**Estado:** borrador no implementado.

**Operación:** usar publisher confirms y publisher returns, persistir mensajes y outbox cuando corresponda. Publisher confirm no demuestra procesamiento por el consumidor. Cada consumidor usa idempotencia y solo ejecuta ACK después de persistir su efecto.

**Pendiente:** material final del profesor, nombres exactos de routing keys/colas, TTL/retención, número de reintentos y política de replay.

## AD-11 — Keycloak

**Decisión propuesta:** conservar el realm `almacen-peliculas` y cliente `almacen-frontend`; cada servicio será OAuth2 Resource Server independiente. No se reemplaza la configuración actual.

**Estado actual observado:** la SPA usa `keycloak-js`, `check-sso` y PKCE S256. El monolito configura Spring Resource Server stateless con issuer/JWKS y un converter que lee `resource_access[almacen-frontend].roles`; las reglas HTTP exigen authorities de permisos en rutas protegidas. `ClienteIdentityService` vincula/aisla el perfil local por claim `sub` y usa claims de perfil disponibles. La integración está pendiente de validación operacional completa; el realm activo no se da por comprobado por el export.

**Pendiente:** validar audiencia (`aud`), confirmar correspondencia entre realm exportado y servidor activo, definir el mapeo de permisos por servicio y decidir autenticación servicio-a-servicio para Compras→Catálogo. El C4 solo muestra validación JWT del usuario y no resuelve token delegado, audiencia ni credencial de servicio. No se presuponen scopes ni clientes de servicio configurados.

## AD-12 — Compatibilidad del frontend

**Decisión propuesta:** conservar las rutas actuales durante migración y usar un proxy/gateway para migrar sin cambiar páginas en un único despliegue.

**Estado:** diseñada.

**Restricciones:** no se elimina `/peliculas/**` ni `/carrito/**` hasta comprobar flujos y autenticación reales.

## AD-13 — Java

**Decisión propuesta:** confirmar Java 21 como objetivo operativo.

**Estado:** pendiente.

**Contexto:** el pom actual declara Java 26; el plan previo/requerimiento documentado no coincide. Esta diferencia debe aprobarse antes de Docker/CI.

## AD-14 — Ratings

**Decisión propuesta:** servicio independiente con persistencia propia; voto único inmutable por `(sub, peliculaId)`, estrellas 1–5 y comentario de consulta. Al crear un rating, se registra Outbox con `ratings.rating.creado`; Catálogo consume de forma idempotente y mantiene promedio/cantidad denormalizados.

**Estado:** implementado para creación única, consulta y proyección de promedio. El evento no transmite comentario, `sub` ni perfil; el consumidor usa `ratingId`, `peliculaId` y estrellas.

**Pendiente:** si se habilitan cambios o borrado de ratings, se deben definir eventos/contratos adicionales y estrategia de reversión del promedio. La garantía de entrega del Outbox de Ratings es al menos una vez, con confirmación de publicación; Catálogo deduplica.

## AD-15 — Notificaciones

**Decisión propuesta:** servicio separado que consume `compras.compra.realizada`, envía el comprobante por SMTP/Mailpit y registra la entrega idempotente por `eventId` y `compraId`.

**Estado:** consumidor, reintentos TTL, DLQ y registro H2 implementados. ACK se realiza después del envío aceptado por SMTP y del registro local; los duplicados ya entregados se ACKean sin reenviar.

**Pendiente:** proveedor de producción, plantilla, retención y tratamiento operativo de DLQ. No se puede garantizar exactamente una vez hacia SMTP: si el relay acepta el correo y el proceso cae antes de persistir la entrega, un reintento puede duplicarlo. WhatsApp queda futuro.

## Riesgos asociados

- Cambios pendientes de Keycloak pueden ser sobrescritos si se ejecutan regeneraciones del realm.
- El uso de H2 en memoria sigue perdiendo datos al reiniciar.
- El perfil `prod` no configura MongoDB, RabbitMQ, SMTP, bases independientes ni volúmenes.
- No existe gateway/API reverse proxy en el estado actual.
- La suite actual no prueba integración real ni broker.

## Aprobaciones necesarias antes de implementar Fase 2

1. Confirmar estructura de repositorio y Maven independiente.
2. Confirmar REST vs ECST para Catálogo–Carrito.
3. Confirmar si se adopta la extensión de reserva atómica temporal al C4, el TTL y el protocolo de consulta/confirmación/liberación/reconciliación.
4. Confirmar modelo de descuentos.
5. Confirmar alcance de Usuarios.
6. Confirmar topología RabbitMQ y material del profesor.
7. Confirmar Java 21 vs Java 26.
8. Confirmar criterios de MongoDB y snapshot de compra.
9. Confirmar que el realm exportado puede reemplazarse solo por migraciones controladas y no manualmente.
10. Confirmar la política de autenticación y autorización de llamadas internas entre servicios, en particular Compras→Catálogo.
