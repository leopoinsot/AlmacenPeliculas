# CP13: Control de stock concurrente

## Caso 13.1: Reservar stock disponible

**Precondiciones**
- La película `1` existe con stock disponible igual a 3.

**Datos de entrada**
- `{"checkoutId":"checkout-A","items":[{"peliculaId":1,"cantidad":2}]}`

**Pasos**
1. Enviar `POST /stock/reservas`.
2. Consultar la reserva con `GET /stock/reservas/checkout-A`.
3. Consultar el stock actualizado de la película.

**Resultado esperado**
- POST responde `201 Created` con estado de reserva activo.
- El stock disponible se reduce en 2 y no queda negativo.

## Caso 13.2: Dos checkouts compiten por la última unidad

**Precondiciones**
- La película `1` tiene stock disponible igual a 1.
- Se preparan dos `checkoutId` distintos: `checkout-A` y `checkout-B`.

**Datos de entrada**
- A: `{"checkoutId":"checkout-A","items":[{"peliculaId":1,"cantidad":1}]}`
- B: `{"checkoutId":"checkout-B","items":[{"peliculaId":1,"cantidad":1}]}`

**Pasos**
1. Enviar las dos solicitudes `POST /stock/reservas` concurrentemente, sin esperar la respuesta de la otra.
2. Consultar el stock final y ambas reservas.

**Resultado esperado**
- Una única solicitud responde `201 Created`; la otra responde `409 Conflict`.
- La suma de unidades reservadas es 1, el stock no es negativo y no existe sobreventa.
- El checkout rechazado no deja una reserva activa ni descuenta stock.

## Caso 13.3: Reintento idempotente y reutilización conflictiva

**Precondiciones**
- `checkout-A` reservó una unidad de la película `1`.

**Datos de entrada**
- Reintento idéntico con `checkout-A` y cantidad 1.
- Reintento conflictivo con `checkout-A` y cantidad 2.

**Pasos**
1. Repetir la solicitud idéntica.
2. Repetir con cantidad modificada.
3. Consultar stock y reserva.

**Resultado esperado**
- El reintento idéntico devuelve la reserva existente sin reducir stock otra vez.
- El reintento con cantidades distintas responde `409 Conflict`.
- El stock y la reserva se mantienen sin cambios tras ambos reintentos.

## Caso 13.4: Rechazar datos de reserva inválidos

**Precondiciones**
- Catálogo está disponible.

**Datos de entrada**
- Checkout vacío, lista de ítems vacía, cantidad cero, cantidad negativa e ID de película nulo.

**Pasos**
1. Enviar cada cuerpo a `POST /stock/reservas`.

**Resultado esperado**
- Cada solicitud responde `400 Bad Request`.
- Ninguna solicitud inválida crea una reserva ni modifica el stock.

## Caso 13.5: Liberar una reserva

**Precondiciones**
- `checkout-A` tiene una reserva activa de una unidad de película `1`.

**Datos de entrada**
- `POST /stock/reservas/checkout-A/liberar`.

**Pasos**
1. Liberar la reserva.
2. Repetir la liberación.
3. Consultar la reserva y el stock.

**Resultado esperado**
- La primera liberación responde `200 OK` y repone una unidad.
- Repetir la liberación no repone stock por segunda vez.
- La reserva queda liberada y el stock coincide con el valor anterior a reservar.
