# Contratos de eventos — borrador

> **Estado:** contratos en borrador técnico. Hay productores/consumidores implementados para Catálogo→Carrito, Compras→Notificaciones y Ratings→Catálogo; la topología y políticas siguen sujetas a validación/aprobación académica.

## Diferencia entre C4 y patrón ECST del profesor

- El C4 nombra RabbitMQ y el exchange `almacen.eventos`, pero no demuestra la topología, payload, routing keys ni semántica.
- El C4 plantea REST síncrono entre Compras y Carrito/Catálogo/Descuentos y un evento `CompraRealizada` únicamente para notificaciones.
- El C4 también propone que Catálogo consuma `rating.creado` y denormalice un promedio.
- ECST puede requerir que el productor publique cambios de entidad y que consumidores mantengan una proyección local en lugar de consultar sincrónicamente.
- El material del profesor no está presente en el repositorio revisado. Por eso no se atribuye un patrón ECST no comprobado ni se elige arbitrariamente un exchange/queue.

La responsabilidad debe separarse: **REST es autoritativo** para validar precio/stock, reservas y operaciones críticas; **RabbitMQ propaga cambios** para inicializar y actualizar proyecciones locales. RabbitMQ no reemplaza REST. La proyección ECST de Carrito es cache/lectura y nunca es fuente de verdad de precio ni stock.

## Topología propuesta

**Exchange principal:** `almacen.eventos` (tipo `topic`, durable).

**Exchange de reintentos:** `almacen.eventos.retry` (tipo `topic`, durable).

**Dead Letter Exchange:** `almacen.eventos.dlx` (tipo `topic`, durable).

**Routing pattern propuesto:** `{dominio}.{entidad}.{accion}`. Para todos los eventos definidos abajo, la `routing key` debe ser idéntica a `eventType`. Nombres, exchanges y bindings aún requieren aprobación.

### Colas, bindings y estrategia de reintentos TTL

- `almacen.eventos`: topic exchange durable para eventos de dominio. Las colas de consumo principales son durables, con `auto-delete=false` y bindings específicos por responsabilidad (por ejemplo, `carrito.catalogo.projection` vinculada a `catalogo.pelicula.*` y `catalogo.stock.actualizado`).
- Mensajes persistentes (`deliveryMode=2`) para todos los eventos y reintentos.
- `almacen.eventos.retry`: topic exchange durable dedicado exclusivamente al enrutamiento hacia colas de espera TTL.
    - Cuando ocurre un fallo transitorio, el consumidor republica el mensaje en `almacen.eventos.retry` con `mandatory=true`, conservando la **routing key original** (por ejemplo, `catalogo.pelicula.actualizada`) e incrementando el header `x-retry-count`.
    - **Retry queues TTL:** existen colas durables de retardo por nivel de espera (por ejemplo, `carrito.catalogo.projection.retry.5s` con `x-message-ttl=5000` y `carrito.catalogo.projection.retry.30s` con `x-message-ttl=30000`), vinculadas a `almacen.eventos.retry` mediante las mismas routing keys de los eventos correspondientes (o mediante header/binding específico por nivel de reintento según el intento `1` o `2`).
    - **Retorno por Dead-Lettering:** ambas retry queues configuran `x-dead-letter-exchange=almacen.eventos` **sin definir** `x-dead-letter-routing-key`. Al expirar el TTL, RabbitMQ redirige el mensaje nuevamente hacia `almacen.eventos` conservando intacta su routing key original, permitiendo que la cola de consumo principal lo reciba a través de su binding habitual.
- **Control de intentos y garantías de entrega:**
    - Límite máximo de **3 intentos totales** (1 entrega inicial + 2 reintentos: 5 s y 30 s) controlado mediante el header `x-retry-count`.
    - Se mantienen activos los **publisher confirms** y **publisher returns** (`mandatory=true`) al publicar en `almacen.eventos.retry`.
    - **Regla de confirmación:** el consumidor **no hace ACK** del mensaje original hasta recibir el publisher confirm de su publicación en `almacen.eventos.retry` (evitando pérdida de mensajes ante caídas del broker o del consumidor durante el reintento).
- `almacen.eventos.dlx` y **DLQ independientes**:
    - Cada cola de consumo principal tiene su propia DLQ durable vinculada a `almacen.eventos.dlx` (por ejemplo, `carrito.catalogo.projection.dlq`), completamente independiente de `almacen.eventos.retry` y de las retry queues.
    - Cuando un error es permanente o `x-retry-count` alcanza el límite de 3 intentos totales, el consumidor rechaza el mensaje (`basic.nack` con `requeue=false`), haciendo que la cola principal lo derive directamente a `almacen.eventos.dlx` hacia su DLQ correspondiente.

## Eventos principales

| `eventType` | Estado | Productor | Consumidor(es) propuesto(s) | Routing key |
|---|---|---|---|---|
| `catalogo.pelicula.creada` | Diseñado, no implementado | Catálogo, después del commit de creación | Carrito (proyección) | `catalogo.pelicula.creada` |
| `catalogo.pelicula.actualizada` | Diseñado, no implementado | Catálogo, después del commit de actualización | Carrito (proyección) | `catalogo.pelicula.actualizada` |
| `catalogo.pelicula.eliminada` | Diseñado, no implementado | Catálogo, después del commit de baja | Carrito (inactivar referencia) | `catalogo.pelicula.eliminada` |
| `catalogo.stock.actualizado` | Diseñado, no implementado | Catálogo, después del commit de transición de disponibilidad | Carrito (proyección de disponibilidad) | `catalogo.stock.actualizado` |
| `ratings.rating.creado` | Implementado con Outbox en Ratings | Ratings, después del commit de creación válida | Catálogo (promedio y cantidad denormalizados) | `ratings.rating.creado` |
| `compras.compra.realizada` | Publicador Outbox y consumidor implementados | Compras, únicamente al confirmar la compra | Notificaciones | `compras.compra.realizada` |

Cada acción usa una clave propia y coincidente con `eventType`. Los eventos de reserva, confirmación y liberación de stock no se confunden con `compras.compra.realizada`: son cambios del estado/disponibilidad del Catálogo; no se propone un evento adicional para cada operación en este borrador.

## Reglas comunes de publicación y consumo

- El productor publica después de confirmar el cambio de su propia base. Para Compras se recomienda Outbox; AFTER_COMMIT no garantiza entrega.
- El consumidor valida `eventType`, `eventVersion`, `aggregateId` y `eventId` antes de aplicar efectos.
- Se registra la entrega por `eventId` o por clave de dominio y se usa una clave única idempotente en la operación afectada.
- Un cambio compatible agrega campos opcionales sin cambiar el significado existente. Un cambio incompatible requiere incrementar `eventVersion` para ese `eventType`; productores y consumidores deben tolerar una ventana de despliegue con versiones coexistentes. Una versión desconocida no se descarta silenciosamente: va a DLQ para inspección/compatibilidad.
- ACK manual: solo después de persistir el resultado idempotente.
- Los errores permanentes se envían directamente a DLQ; los transitorios siguen la estrategia de reintentos con colas TTL descrita abajo.
- NACK sin requeue no implementa por sí solo reintentos: en este diseño se usa para errores permanentes o para enviar a DLQ una vez agotado el límite.
- Publisher confirms detectan aceptación del broker; publisher returns, con `mandatory=true`, detectan que el mensaje no se pudo enrutar por falta de binding.
- Una confirmación del broker no demuestra que el consumidor procesó el mensaje; se mantiene una separación entre publish confirmado y processing confirmado.

## Payloads base

### Envoltorio común propuesto

```json
{
  "eventId": "uuid",
  "eventType": "catalogo.pelicula.creada",
  "eventVersion": 1,
  "occurredAt": "2026-12-02T17:20:48Z",
  "aggregateId": "pelicula-id",
  "correlationId": "uuid",
  "causationId": null,
  "payload": {}
}
```

Todos los eventos, incluida `compras.compra.realizada`, usan exactamente este envelope. `eventVersion` versiona el esquema de ese tipo de evento; `correlationId` enlaza el flujo de negocio y `causationId` identifica el evento/solicitud que lo originó, o es `null` cuando no aplica. Los campos específicos van dentro de `payload`. No se usa `occurredAt` como secuencia de orden.

### Versionado de eventos y proyecciones de Catálogo

`eventVersion` no ordena cambios del agregado: identifica la versión del contrato de ese `eventType`. Para el orden de cambios se propone **una versión independiente por flujo de proyección**:

- `peliculaVersion`: secuencia monotónica por película para creación, actualización y eliminación de datos de presentación/estado.
- `stockVersion`: secuencia monotónica independiente por película para todos los cambios de disponibilidad.

Se elige esta alternativa frente a una versión global por película porque Carrito consume/actualiza dos proyecciones lógicas independientes; un evento de stock no debe hacer que se descarte una actualización de título válida, ni viceversa. Cada consumidor persiste ambas secuencias por `peliculaId`. Los eventos duplicados o con versión menor o igual a la almacenada se ignoran. Un salto de secuencia se trata como hueco: se reconcilia esa proyección con Catálogo y no se usa el dato cacheado para decisiones críticas hasta reconciliar. Los eventos recibidos fuera de orden se retienen temporalmente o disparan reconciliación; no se aplican hasta tener continuidad de secuencia. No se usa timestamp como sustituto de secuencia.

### Contratos por evento

#### `catalogo.pelicula.creada` v1

**Momento:** después de confirmar el alta de la película y sus relaciones propias.

**Necesidad del consumidor:** Carrito necesita ID/título/imágenes/activo; no necesita actores, directores ni sinopsis completa. El stock inicial se comunica por separado mediante `catalogo.stock.actualizado`.

```json
{
  "eventId": "uuid",
  "eventType": "catalogo.pelicula.creada",
  "eventVersion": 1,
  "occurredAt": "2026-12-02T17:20:48Z",
  "aggregateId": "42",
  "correlationId": "uuid",
  "causationId": null,
  "payload": {
    "peliculaId": 42,
    "titulo": "Ejemplo",
    "imagenChica": "https://...",
    "activo": true,
    "precioCacheMinor": 250000,
    "moneda": "ARS",
    "peliculaVersion": 1
  }
}
```

`precioCacheMinor` es informativo para mostrar el carrito y no autoriza una venta. Catálogo sigue siendo la autoridad para validar el precio vigente durante la compra; Compras debe consultar Catálogo antes de confirmar/reservar.

#### `catalogo.pelicula.actualizada` v1

**Momento:** después de persistir cambios de presentación, precio o estado de la película.

```json
{
  "eventId": "uuid",
  "eventType": "catalogo.pelicula.actualizada",
  "eventVersion": 1,
  "occurredAt": "2026-12-02T17:20:48Z",
  "aggregateId": "42",
  "correlationId": "uuid",
  "causationId": null,
  "payload": {
    "peliculaId": 42,
    "titulo": "Ejemplo",
    "imagenChica": "https://...",
    "activo": true,
    "precioCacheMinor": 250000,
    "moneda": "ARS",
    "peliculaVersion": 2
  }
}
```

**Necesidad del consumidor:** Carrito necesita el mínimo para actualizar la proyección; ningún consumidor recibe entidades JPA ni datos personales.

Este evento describe cambios de presentación, precio y metadata. `precioCacheMinor` es un entero en unidades menores de la moneda indicada, solo informativo y nunca autoritativo; una operación de compra consulta Catálogo. No contiene stock, entidades JPA, actores/directores completos ni datos personales.

#### `catalogo.pelicula.eliminada` v1

**Momento:** después de confirmar la baja lógica o física de la película.

```json
{
  "eventId": "uuid",
  "eventType": "catalogo.pelicula.eliminada",
  "eventVersion": 1,
  "occurredAt": "2026-12-02T17:20:48Z",
  "aggregateId": "42",
  "correlationId": "uuid",
  "causationId": null,
  "payload": {
    "peliculaId": 42,
    "peliculaVersion": 3
  }
}
```

**Necesidad del consumidor:** únicamente desactivar referencias en la proyección; no envía datos personales ni cuerpo completo de película.

**Secuencia en baja física:** `peliculaVersion` no puede depender de una fila eliminada. Se recomienda baja lógica. Si se requiere borrado físico, Catálogo debe conservar un tombstone o registro persistente de versiones por `peliculaId`, con la última `peliculaVersion`, y publicar la baja desde ese registro/outbox dentro de la misma unidad transaccional. Las recreaciones del mismo ID, si alguna vez se permiten, continúan desde esa secuencia. No se debe consultar la entidad ya eliminada para recuperar su versión.

#### `catalogo.stock.actualizado` v1

```json
{
  "eventId": "uuid",
  "eventType": "catalogo.stock.actualizado",
  "eventVersion": 1,
  "occurredAt": "2026-12-02T17:20:48Z",
  "aggregateId": "42",
  "correlationId": "uuid",
  "causationId": "uuid",
  "payload": {
    "peliculaId": 42,
    "stockDisponible": 6,
    "stockVersion": 7,
    "motivo": "RESERVA"
  }
}
```

**Momento:** después de que Catálogo persiste una transición de stock. Motivos:

- `RESERVA`: unidades pasan de disponibles a reservadas; disminuye `stockDisponible`.
- `RESERVA_CONFIRMADA`: la reserva se convierte en venta comprometida. Como la reserva ya redujo disponibilidad, `stockDisponible` normalmente no cambia; se puede emitir el evento para avanzar `stockVersion` y dar trazabilidad.
- `RESERVA_LIBERADA`: unidades reservadas vuelven a disponibles; aumenta `stockDisponible`.
- `AJUSTE_ADMINISTRATIVO`: corrección explícita de existencias; el valor se actualiza al valor resultante.
- `DEVOLUCION`: unidades retornan a disponibles solo después de comprobar que vuelven a estar vendibles; de lo contrario no se incrementa.
- `ALTA_INICIAL`: stock inicial asignado al crear la película; se publica como evento separado después de `catalogo.pelicula.creada`.

**Necesidad del consumidor:** Carrito solo necesita ID, stock disponible cacheado y `stockVersion`. `stockDisponible` significa unidades físicas menos reservas activas; no es una autorización de venta. No es necesario enviar precios ni datos personales.

Este evento es independiente del evento de película y solo actualiza la proyección de disponibilidad. `stockDisponible` también es cache: la operación crítica revalida stock por REST o reserva en Catálogo.

La reserva y la confirmación de compra son operaciones diferentes. La primera separa unidades disponibles; la segunda finaliza la venta en Compras y confirma la reserva con Catálogo. El evento de stock nunca sustituye `compras.compra.realizada`.

Si Carrito recibe `catalogo.stock.actualizado` antes de `catalogo.pelicula.creada`, conserva una entrada provisional de proyección indexada por `peliculaId`, con `stockDisponible` y `stockVersion`, aunque todavía no tenga datos de presentación ni `peliculaVersion`. No descarta el evento válido. Cuando llega el evento de película, Carrito integra sus datos de presentación según `peliculaVersion` sin reiniciar ni sobrescribir el stock provisional; ambos flujos permanecen independientes. Mientras falte la información de película activa, esa entrada no basta para permitir operaciones sobre el carrito y la validación autoritativa sigue correspondiendo a Catálogo.

#### `ratings.rating.creado` v1

```json
{
  "eventId": "uuid",
  "eventType": "ratings.rating.creado",
  "eventVersion": 1,
  "occurredAt": "2026-12-02T17:20:48Z",
  "aggregateId": "rating-uuid",
  "correlationId": "uuid",
  "causationId": null,
  "payload": {
    "ratingId": "rating-uuid",
    "peliculaId": 42,
    "estrellas": 5
  }
}
```

**Momento:** después de persistir un rating válido en Ratings.

**Necesidad del consumidor:** Catálogo necesita `peliculaId`, la valoración numérica y un identificador único para deduplicar y calcular promedio y cantidad. El comentario completo no es necesario para ese cálculo y se omite; tampoco se transmite `sub` ni perfil del cliente. El comentario permanece en Ratings para la funcionalidad de consulta definida por el C4.

Ratings es de creación única e inmutable en el contrato actual: cada usuario puede crear un solo rating por película, y su comentario/estrellas no se modifican ni eliminan. Si se permite modificar o eliminar, se requieren contratos adicionales que compensen/reconstruyan promedios; este evento no modela dichas operaciones.

#### `compras.compra.realizada` v1

Payload mínimo para notificación (si la compra alcanzó el estado confirmado definido por el flujo de checkout):

```json
{
  "eventId": "uuid",
  "eventType": "compras.compra.realizada",
  "eventVersion": 1,
  "occurredAt": "2026-12-02T17:20:48Z",
  "aggregateId": "compra-uuid",
  "correlationId": "checkout-uuid",
  "causationId": "uuid",
  "payload": {
    "compraId": "compra-uuid",
    "emailDestino": "cliente@ejemplo.test",
    "nombreDestinatario": "Cliente",
    "fechaCompra": "2026-12-02T17:20:48Z",
    "moneda": "ARS",
    "subtotalMinor": 500000,
    "descuentoAplicadoMinor": 25000,
    "totalFinalMinor": 475000,
    "items": [
      {
        "tituloSnapshot": "Ejemplo",
        "cantidad": 2,
        "precioUnitarioSnapshotMinor": 250000,
        "subtotalMinor": 500000
      }
    ]
  }
}
```

**Momento:** únicamente cuando Compras considera la compra confirmada conforme al flujo de checkout aprobado y persiste el evento en Outbox con el cambio de estado. No se publica para una reserva pendiente, checkout fallido o expirado.

**Necesidad del consumidor:** Notificaciones necesita email destino, nombre de saludo y detalle del comprobante. No necesita `sub`, dirección completa, perfil, credenciales ni referencias JPA. Estos datos personales se limitan a esta cola y al tiempo de retención requerido para envío/reintento; otros consumidores no reciben este evento.

El contrato no implica una decisión de política de retención legal; esa retención sigue pendiente.

Todos los importes monetarios usan nombres con sufijo `Minor` y se expresan como enteros en unidades menores de `moneda` (por ejemplo, centavos para ARS), nunca como `float`/`double`: `precioUnitarioSnapshotMinor`, `subtotalMinor` (tanto por ítem como por compra), `descuentoAplicadoMinor` y `totalFinalMinor`. El subtotal del ítem es cantidad × precio unitario antes del descuento (2 × 250000 = 500000); `subtotalMinor` de compra es la suma de subtotales de ítem antes del descuento (500000); `descuentoAplicadoMinor` es el descuento total aplicado a la compra (25000); `totalFinalMinor = subtotalMinor - descuentoAplicadoMinor = 475000`. La moneda real del sistema y su escala según ISO 4217 requieren confirmación antes de cerrar el contrato.

## Colas, bindings y DLX propuestos

- `carrito.catalogo.projection.q`: bindings exactos a `catalogo.pelicula.creada`, `catalogo.pelicula.actualizada`, `catalogo.pelicula.eliminada` y `catalogo.stock.actualizado`.
- `catalogo.rating.promedio.q`: binding exacto a `ratings.rating.creado`.
- `notificaciones.compra.q`: binding exacto a `compras.compra.realizada`.
- `carrito.catalogo.projection.dlq`, `catalogo.rating.promedio.dlq` y `notificaciones.compra.dlq`, enlazadas al exchange `almacen.eventos.dlx`.
- Por cada cola principal se crean colas de retry durables: `<cola>.retry.5s` con TTL de 5 s y `<cola>.retry.30s` con TTL de 30 s. La aplicación publica en ellas mediante el exchange default de RabbitMQ y el nombre exacto de la cola.
- Al expirar, cada retry queue usa el DLX nativo `almacen.eventos`, sin sobreescribir la routing key original; la cola principal tiene bindings para esas claves y recibe la reentrega.
- Cada cola principal declara `x-dead-letter-exchange=almacen.eventos.dlx` y `x-dead-letter-routing-key=<cola>.dlq`. Las DLQ se bindean a esa clave exacta.
- Las colas principales, retry y DLQ son durables; los mensajes son persistentes. TTL/DLX son características nativas de RabbitMQ; no se presupone `x-delayed-message` ni plugin externo.
- **Estrategia por consumidor:** en el primer fallo transitorio, el consumidor publica una copia a `.retry.5s` con `retryCount=1`; en el segundo, a `.retry.30s` con `retryCount=2`. Debe recibir confirmación positiva y no recibir publisher return antes de ACKear el mensaje original. Al tercer fallo de procesamiento, publica a la DLQ y ACKea el original solo después de confirmar el publish. El límite es tres intentos de procesamiento total (inicial + dos reintentos).
- Un error permanente se publica directamente a la DLQ con el motivo técnico y luego se ACKea el original solo tras confirmar la publicación a la DLQ.
- Si no se puede publicar a retry/DLQ, el consumidor no ACKea la entrega. Debe pausar/reducir consumo y reconectar con backoff de aplicación; no debe emitir NACK/requeue en un bucle inmediato.
- El consumidor valida `retryCount`; valor inválido o superior al límite se envía a DLQ. No se confía en un ciclo de TTL/DLX para limitar reintentos: el contador explícito lo hace finito.
- El `retryCount` se transporta como header de transporte, no cambia el envelope ni el payload de dominio. El evento conserva su `eventId` al reintentarse.
- La transferencia TTL/DLX ocurre dentro del broker y no tiene publisher confirm de la aplicación. La garantía práctica depende del tipo/configuración de colas y la versión de RabbitMQ; la selección de colas para DLX al menos una vez, si se requiere, queda pendiente de validar contra la versión del entorno académico.
- La elección entre colas clásicas y quorum queda pendiente. Las garantías de dead-lettering y transferencia dependen del tipo de cola, las opciones de configuración y la versión de RabbitMQ; deben verificarse frente a la versión que se despliegue. No se asume que DLX por sí sola sea una transferencia sin pérdida.

## ACK, clasificación de errores y fallo de procesamiento

- Consumidores usan ACK manual: ACK solo después de persistir el efecto idempotente y registrar `eventId`/clave de dominio.
- **Transitorio:** timeout a base/servicio, indisponibilidad de dependencia o recurso temporal; publica a la siguiente retry queue, según el límite definido arriba.
- **Permanente:** payload inválido, versión de contrato no soportada o violación de regla no recuperable sin intervención; se envía a DLQ sin reintentar.
- NACK sin requeue no implementa por sí solo reintentos. En esta propuesta, el control de intentos y la republicación a colas TTL son explícitos. Evitar `requeue=true` automático para fallos de negocio.
- Replay manual solo después de corregir el procesamiento y conservar idempotencia.
- Publisher confirms: el publicador marca el outbox como publicado solo al recibir confirmación positiva del broker.
- Publisher returns: si el broker devuelve un mensaje por falta de binding/routing enrutable, el publicador conserva el registro pendiente y reporta una alerta; no lo marca publicado.
- Publisher confirm demuestra que el broker recibió el mensaje, no que el consumidor terminó. El ACK del consumidor demuestra el efecto local correspondiente.

## Consistencia entre Compras y RabbitMQ

- Diseño recomendado: **Transactional Outbox** dentro de Compras. La compra y la entrada outbox se persisten juntas en MongoDB.
- Si compra y outbox están en colecciones separadas, su atomicidad exige una transacción MongoDB; MongoDB debe usar una configuración compatible con transacciones, como un replica set. Para Docker Compose local implicaría iniciar MongoDB con `--replSet`, inicializar el replica set y esperar su estado saludable antes de que Compras se conecte. Un replica set de un solo nodo sirve para habilitar transacciones en desarrollo, pero no proporciona alta disponibilidad. Esto es un requisito de despliegue diseñado, no una modificación realizada al Compose actual.
- Un publicador independiente toma eventos pendientes y publica a `almacen.eventos`. Se considera publicado cuando RabbitMQ devuelve publisher confirm positivo y no hay publisher return/no-enrutamiento; entonces marca la entrada como publicada.
- Si RabbitMQ no responde o el publish no se confirma, el outbox queda pendiente y se reintenta con backoff; no se informa publicado ni se borra el registro.
- Si RabbitMQ confirma y el publicador se cae antes de marcar la entrada publicada, esta se publicará nuevamente al reiniciar. Es entrega al menos una vez, por lo que duplicados son esperables.
- El consumidor evita repetir efectos persistentes mediante una inbox/tabla de eventos procesados con índice único `eventId`, escrita en la misma transacción que su cambio de proyección/estado. Un duplicado ya registrado se ACKea sin repetir el efecto.
- Catálogo y Ratings también tienen una ventana entre commit local y publicación. Se recomienda que cada productor use Outbox en su propia persistencia o tenga un mecanismo de reconciliación; la alternativa definitiva queda pendiente y no se asume garantía por AFTER_COMMIT.
- AFTER_COMMIT es una alternativa transitoria simple, pero existe una ventana real de pérdida entre el commit de la compra y la llamada al broker si el proceso cae o RabbitMQ falla.
- Outbox tampoco garantiza entrega de extremo a extremo si el broker pierde su disco, el publicador no recibe confirmaciones o se ejecuta sin persistencia duradera.
- Outbox no ofrece procesamiento exactamente una vez. Para SMTP, incluso con una clave idempotente local, puede haber ambigüedad si el servidor acepta el correo y Notificaciones cae antes de registrar el resultado; la duplicación externa no puede descartarse sin soporte idempotente del proveedor.

### Orden de publicación por agregado

- Cada registro Outbox conserva un orden por flujo: `peliculaVersion`, `stockVersion` o la secuencia propia de compra, según corresponda. `peliculaVersion` y `stockVersion` son flujos independientes; no se promete un orden total entre cambios de presentación y stock, y sus consumidores no deben depender de ese orden cruzado.
- Para no intercalar eventos del mismo agregado y flujo desde varias instancias, el publicador debe asignar cada par `(aggregateId, flujo)` a una partición con un único propietario activo y publicar en orden; no toma el evento siguiente de ese flujo hasta confirmar y marcar el anterior. La adquisición/expiración de leases y el fencing de publicadores requieren diseño y validación antes de implementar.
- Esta serialización no impide que una publicación confirmada se repita si el proceso cae antes de marcar Outbox. El duplicado conserva `eventId` y secuencia.
- Si no se puede garantizar el orden en origen, Carrito y los demás consumidores aplican únicamente la secuencia siguiente por agregado; ignoran duplicados/antiguos y, ante huecos o llegada fuera de orden, retienen o descartan temporalmente la proyección afectada y reconcilian con Catálogo/snapshot. `occurredAt` no resuelve el orden.

## Inicialización y reconstrucción de la proyección

- Catálogo debe ofrecer una carga inicial o snapshot reproducible para reconstruir la proyección de Carrito; el mecanismo HTTP exacto es pendiente de diseño.
- Durante la carga inicial se registran `peliculaVersion` y `stockVersion` por película.
- La inicialización debe definir un punto de corte consistente `snapshotCut` como metadato de la respuesta de snapshot (no como nuevo campo del envelope): Catálogo captura la vista y las versiones independientes de cada película en ese punto; el consumidor empieza a recibir y almacenar eventos antes de solicitar el snapshot.
- Si el snapshot se pagina, todas sus páginas deben leerse de la misma vista lógica correspondiente a ese `snapshotCut`; no basta con que cada página sea consistente por separado. El token/cursor de paginación debe mantener el mismo corte, de modo que altas, cambios o bajas ocurridos mientras se recorren las páginas no aparezcan mezclados en distintos estados.
- Carrito instala el snapshot y luego procesa los eventos almacenados con versión posterior a la versión de ese mismo flujo incluida para cada película. Si un evento recibido durante la carga tiene versión igual o menor a la del snapshot, se ignora; si es posterior, se aplica en orden. Nunca se compara `peliculaVersion` con `stockVersion`.
- Si no es posible establecer una vista paginada consistente, el mecanismo equivalente debe fijar un cursor/corte de lectura reproducible y bufferizar todos los eventos posteriores a ese corte antes de aplicar páginas; al terminar, se integran por `peliculaVersion` y `stockVersion` independientes. Un snapshot no puede sobrescribir una versión de evento más reciente. Huecos se reconcilian con Catálogo.
- La reconstrucción completa reemplaza el contenido cacheado sin descartar los eventos posteriores al corte.
- Ante corrupción, pérdida de cola o cualquiera de las versiones inconsistente se debe volver a cargar la proyección desde Catálogo.

El contrato del token/corte y su soporte para snapshots paginados no están implementados y requieren diseño antes de activar la proyección.

## Eventos duplicados o desactualizados

- Consumir por `eventId` y registrar una tabla/colección de eventos procesados.
- Para cada flujo, ignorar eventos con versión menor o igual a la versión almacenada de ese mismo flujo; no comparar `peliculaVersion` con `stockVersion`.
- Ante huecos de versión o salida fuera de rango, Catálogo debe poder reconciliar la película mediante REST/snapshot inicial.
- No inferir la versión solo por `occurredAt`; versiones distintas pueden ocurrir dentro del mismo segundo.
- Para compra: aceptar `idempotencyKey` del intento de checkout y usar `compraId` único.
- Para Carrito: mantener por película las secuencias independientes `peliculaVersion` y `stockVersion`.
- Para Ratings: usar `ratingId` único para evitar promedio doble.
- Para notificaciones: usar `compraId/eventId` como clave de envío para evitar correos duplicados.

La deduplicación local de Notificaciones reduce repeticiones, pero SMTP no ofrece idempotencia transaccional con H2. Si el relay acepta el correo y la aplicación cae antes de registrar la entrega, el reintento puede enviar un duplicado; no se afirma exactly-once externo.

## Retención y fallos

- Pendiente fijar TTL/retención de colas y DLQ.
- Los mensajes del contrato deben ser explícitos sobre no incluir datos personales innecesarios.
- La compra puede conservar email en el documento, pero el evento no debe ampliar exposición más allá de Notificaciones.
- Verificar serialización JSON, compatibilidad hacia atrás y schema registry antes de desplegar.

## Privacidad y minimización por consumidor

- **Carrito:** recibe solo película, título, imagen, activo y una versión cacheada de precio/stock. No recibe email, perfil, descuentos personales ni historial.
- **Notificaciones:** recibe `compraId`, email/nombre necesarios para entregar el comprobante e items mínimos. No recibe credenciales, `sub` innecesario para UI ni datos JPA internos.
- **Catálogo como consumidor de Ratings:** recibe `peliculaId`, estrellas e `ratingId`; no recibe comentario, perfil ni `sub`.
- Compras mantiene los datos personales/snapshot requeridos por el historial y compliance en MongoDB; el evento publicado debe ser una proyección mínima para sus consumidores.
- Cualquier dato personal en un evento debe justificar su responsabilidad y quedar sujeto a retención mínima.

## Alcance del contrato de Ratings

`ratings.rating.creado` presupone que una valoración es de creación única e inmutable: se publica una vez después de persistirla y Catálogo la contabiliza de forma idempotente. Si el producto permite modificar o eliminar valoraciones, este evento no basta para mantener correctamente promedio y cantidad; se deberán definir contratos adicionales de actualización y eliminación, con su efecto compensatorio sobre las métricas.

## Flujo Catálogo → Carrito

### Implementado

Ninguno.

### Diseñado

Catálogo publica por separado cambios de película y cambios de stock. Carrito inicializa/reconstruye una proyección y aplica eventos posteriores con deduplicación y control de versión. Al agregar o confirmar, usa REST para validar precio/stock vigente: la proyección no es autoritativa.

## Flujo Compras → Notificaciones

### Implementado

Ninguno.

### Diseñado

Compras publica `compras.compra.realizada` solo al persistir el estado confirmado y el registro outbox conforme al flujo aprobado; Notificaciones consume, registra la clave `eventId`/`compraId` e intenta SMTP. No se publica para una reserva pendiente. El C4 no define todos los detalles de reintento, DLQ ni idempotencia, que siguen como diseño propuesto.

## Proyección ECST propuesta

Catálogo es fuente de verdad de catálogo y stock. Carrito mantiene una proyección mínima. Compras mantiene snapshots de los precios al confirmar. Ratings mantiene su propio total. Esta es una política propuesta, no implementada.

## Decisiones pendientes

- Confirmar nombres finales de eventos, routing keys y colas con el profesor.
- Proveer material del profesor RabbitMQ/MCP para alinear exchange/colaboración.
- Confirmar política de reintentos, valores TTL y tratamiento/replay de DLQ.
- Confirmar Outbox y topología MongoDB replica set en la entrega académica.
- Definir manejo de huecos durante snapshot/reconstrucción de proyecciones.
- Confirmar política de descuento y privacidad del payload.
- Confirmar qué transiciones exactas establecen el estado confirmado de compra antes de publicar `compras.compra.realizada`.
- Confirmar tratamiento de errores SMTP ambiguos y retención del email en Notificaciones.
- Confirmar moneda/escala de importes y usarla coherentemente en todos los contratos de precio y compra.
- Confirmar baja lógica o política de tombstones/registro persistente para bajas físicas.
- Diseñar el punto de corte para snapshot (incluida paginación) y la asignación/fencing de particiones de Outbox.
- Confirmar colas clásicas o quorum y validar garantías de DLX con la versión/configuración RabbitMQ objetivo.
- Confirmar si Ratings será inmutable o tendrá eventos de actualización/eliminación.
