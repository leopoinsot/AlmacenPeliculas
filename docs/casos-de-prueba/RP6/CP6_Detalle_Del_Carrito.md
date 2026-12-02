# CP6: Consulta del carrito y sus totales

## Escenario: Consultar los ítems del carrito

**Given** que existe un cliente con dos o más ítems en su carrito  
**When** el cliente autenticado consulta `GET /carrito`  
**Then** la API responde `200 OK` con el DTO del carrito y la lista de ítems  
**And** cada ítem contiene su ID y el DTO de la película asociada  
**And** la cantidad se representa mediante ítems repetidos; el DTO no tiene campos de cantidad, precio unitario ni subtotal por ítem

## Escenario: Consultar el total del carrito

**Given** que el carrito contiene ítems de películas con precios conocidos  
**When** el cliente autenticado consulta `GET /carrito/total`  
**Then** la API responde `200 OK` con la suma del precio de cada ítem

## Escenario: Consultar cantidad de ítems

**Given** que el carrito contiene varios ítems, incluidos ítems de la misma película  
**When** el cliente autenticado consulta `GET /carrito/cantidad`  
**Then** la API responde `200 OK` con el número total de ítems del carrito

## Escenario: Consultar un carrito vacío

**Given** que el cliente existe y su carrito no contiene ítems  
**When** el cliente autenticado consulta `GET /carrito`, `/carrito/cantidad` y `/carrito/total`  
**Then** el carrito devuelve una lista vacía, la cantidad es `0` y el total es `0.0`

## Escenario: Verificar descuentos en el total

**Given** que hay descuentos definidos en el sistema  
**When** se consulta el total del carrito  
**Then** el total se calcula sin aplicar descuentos, porque el cálculo actual suma el precio de cada ítem y no consulta descuentos

## Escenario: Impedir consultar el carrito de otra identidad

**Given** que se consulta el carrito sin un token válido con rol `carrito:cliente`  
**When** se solicita `GET /carrito`  
**Then** la API responde `401 Unauthorized` o `403 Forbidden`  
**And** los endpoints no aceptan un ID de cliente en la URL
