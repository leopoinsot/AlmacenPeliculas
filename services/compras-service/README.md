# compras-service

## Propósito

Vertical dueño del checkout y del historial de compras. Orquesta la consulta del carrito, validaciones de Catálogo y Descuentos, reserva de stock y persistencia de la compra.

## Persistencia propia

MongoDB propio (base `almacen_compras` por defecto; configurable con `COMPRAS_MONGODB_URI`). Almacena compras, intentos de checkout y Outbox en documentos.

## Endpoints HTTP

| Método | Ruta | Uso |
|---|---|---|
| `POST` | `/compras` | Ejecutar checkout; requiere JWT e `Idempotency-Key` |
| `GET` | `/compras` | Consultar historial del cliente autenticado |
| `GET` | `/compras/{id}` | Consultar estado o detalle de compra propia |

Una compra en proceso puede responder `202 Accepted`; una compra confirmada responde `201 Created`.

## Eventos RabbitMQ

Exchange de dominio: `almacen.eventos` (`topic`).

- **Publica:** `compras.compra.realizada` mediante Outbox al confirmar la compra.
- **Consume:** ninguno.
