# notificaciones-service

## Propósito

Vertical consumidor de compras confirmadas; procesa el evento de compra y envía al cliente el comprobante por email.

## Persistencia propia

Base relacional propia mediante JPA (H2 por defecto en configuración local, configurable con `NOTIFICACIONES_DB_URL`). Conserva los registros locales usados para evitar procesar repetidamente una notificación.

## Endpoints HTTP

| Método | Ruta | Uso |
|---|---|---|
| `GET` | `/notificaciones/health` | Estado de salud del servicio (`UP`) |

## Eventos RabbitMQ

Exchange de dominio: `almacen.eventos` (`topic`).

- **Consume:** `compras.compra.realizada` en `notificaciones.compra.q`; los errores transitorios se reintentan y los permanentes o agotados se enrutan a la DLQ.
- **Publica:** ninguno.
