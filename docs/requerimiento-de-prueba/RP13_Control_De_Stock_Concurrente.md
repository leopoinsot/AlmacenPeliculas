# RP13: Control de stock concurrente

**Historia de usuario:** HU-18: Controlar la concurrencia de stock

## Descripción

Validar reservas atómicas e idempotentes frente a checkouts concurrentes para asegurar que la suma de las unidades reservadas no supere el stock disponible y que una falta de stock se represente con `409 Conflict`.

## Alcance y datos

- API: `POST /stock/reservas`, `POST /stock/reservas/{checkoutId}/confirmar`, `POST /stock/reservas/{checkoutId}/liberar` y `GET /stock/reservas/{checkoutId}`.
- Película de prueba con stock inicial igual a 1.
- Solicitud de reserva: `{"checkoutId":"checkout-A","items":[{"peliculaId":1,"cantidad":1}]}`.

## Criterios de aceptación de prueba

- Una reserva válida responde `201 Created` y reduce las unidades disponibles una sola vez.
- Dos checkouts distintos que compiten por la última unidad producen exactamente una reserva exitosa y un `409 Conflict`; nunca stock negativo.
- Un reintento con el mismo `checkoutId` y las mismas cantidades es idempotente; cambiar cantidades con ese ID responde `409 Conflict`.
- Cantidad nula, cero o negativa, lista vacía o falta de `checkoutId` responde `400 Bad Request`.
- Liberar una reserva activa repone el stock una vez; confirmar una reserva libera el stock reservado para la venta y una reserva ya terminada no se reactiva.
