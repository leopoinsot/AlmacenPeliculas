# CP7: Quitar producto del carrito

## Escenario: Quitar un ítem existente del carrito propio

**Given** que existe un cliente cuyo carrito contiene el ítem indicado  
**When** el cliente autenticado envía `DELETE /carrito/items/{idItemCarrito}`  
**Then** la API responde `204 No Content`  
**And** el ítem se elimina y los siguientes cálculos de cantidad y total consideran únicamente los ítems restantes

## Escenario: Quitar el último ítem

**Given** que el carrito del cliente contiene un único ítem  
**When** se elimina ese ítem  
**Then** el carrito queda con una lista vacía  
**And** las consultas posteriores de cantidad y total devuelven `0` y `0.0`

## Escenario: Intentar quitar un ítem que no existe en el carrito propio

**Given** que el ítem indicado no está en el carrito del cliente  
**When** se envía la solicitud de eliminación  
**Then** se lanza `NoSuchElementException`  
**And** la API responde `404 Not Found` y el carrito permanece sin cambios

## Escenario: Intentar quitar un ítem perteneciente a otro cliente

**Given** que el ítem existe, pero pertenece al carrito de otro cliente  
**When** el primer cliente intenta eliminarlo desde su propio carrito  
**Then** el ítem no se encuentra en el carrito del cliente solicitante  
**And** la API responde `404 Not Found` sin modificar el carrito ajeno

## Escenario: Rechazar la eliminación sin autenticación de cliente

**Given** que la solicitud no tiene un token válido con rol `carrito:cliente`  
**When** se envía `DELETE /carrito/items/{idItemCarrito}`  
**Then** la API responde `401 Unauthorized` o `403 Forbidden` sin modificar ningún carrito
