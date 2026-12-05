# HU-18: Controlar la concurrencia de stock

**Como:** cliente que confirma una compra  
**Necesito:** que el stock se reserve de forma atómica durante el checkout.  
**Para:** evitar que dos compras concurrentes vendan las mismas unidades.

**Cubre:** RF-15  
**Prioridad:** Final

## Criterios de aceptación

### Escenario: reservar stock disponible

**Given** que una película tiene unidades disponibles suficientes  
**When** el checkout solicita reservar una cantidad positiva  
**Then** la reserva se crea y el stock disponible se actualiza atómicamente

### Escenario: rechazar una reserva concurrente sin stock suficiente

**Given** que queda una unidad y dos checkouts distintos intentan reservarla concurrentemente  
**When** ambas solicitudes compiten por la misma película  
**Then** solo una reserva se confirma  
**And** la otra responde `409 Conflict` por falta de stock  
**And** el stock nunca queda negativo ni se sobrevende

### Escenario: repetir idempotentemente la reserva

**Given** que ya existe una reserva con un `checkoutId` y las mismas cantidades  
**When** se reintenta la solicitud con ese mismo `checkoutId`  
**Then** se devuelve la reserva existente sin descontar stock por segunda vez

### Escenario: impedir reutilizar un checkout con cantidades distintas

**Given** que ya existe una reserva para un `checkoutId`  
**When** se reutiliza el identificador con otras cantidades  
**Then** la API responde `409 Conflict` y no altera la reserva ni el stock
