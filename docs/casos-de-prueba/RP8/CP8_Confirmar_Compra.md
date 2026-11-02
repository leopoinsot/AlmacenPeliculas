# CP8: Confirmar compra

## Escenario: Confirmar una compra con stock suficiente

**Given** que existe un cliente cuyo carrito no está vacío y hay stock suficiente para cada película  
**When** se envía `POST /carrito/{idCliente}/comprar`  
**Then** la API responde `201 Created` con el DTO de compra  
**And** se guarda una compra con sus detalles y el total calculado  
**And** se descuenta del stock la cantidad comprada de cada película  
**And** el carrito queda vacío

## Escenario: Consolidar unidades repetidas en el detalle de compra

**Given** que el carrito contiene varios ítems de una misma película y hay stock suficiente  
**When** se confirma la compra  
**Then** la compra contiene un detalle para esa película con la cantidad de ítems agrupada  
**And** el subtotal se calcula con el precio unitario de la película al confirmar la compra

## Escenario: Rechazar la compra con el carrito vacío

**Given** que el cliente existe y su carrito está vacío  
**When** se envía `POST /carrito/{idCliente}/comprar`  
**Then** `generarCompra()` lanza `IllegalStateException`  
**And** el manejador genérico responde `500 Internal Server Error`  
**And** no se guarda una compra

## Escenario: Rechazar la compra por stock insuficiente

**Given** que el carrito no está vacío y al menos una película tiene menos stock que la cantidad requerida  
**When** se confirma la compra  
**Then** `generarCompra()` lanza `IllegalStateException` antes de descontar stock  
**And** el manejador genérico responde `500 Internal Server Error`  
**And** no se crea la compra, no se reduce el stock y el carrito no se vacía

## Escenario: Confirmar una compra de cliente inexistente

**Given** que no existe el cliente indicado  
**When** se envía `POST /carrito/{idCliente}/comprar`  
**Then** se lanza `NoSuchElementException`  
**And** la API responde `404 Not Found`

## Escenario: Verificar descuentos aplicados a la compra

**Given** que se confirma una compra con stock suficiente  
**When** se inspecciona el DTO de la compra  
**Then** `descuentoAplicado` es `0.0` y el total es la suma de los subtotales  
**And** no se aplican descuentos en la lógica de compra actual

## Escenario: Verificar autenticación en la compra

**Given** que se invoca `POST /carrito/{idCliente}/comprar` sin credenciales  
**When** el controlador procesa la solicitud  
**Then** el endpoint no exige autenticación ni verifica que el solicitante sea el cliente indicado, según el código revisado
