# CP6: Consulta del carrito y sus totales

## Escenario: Consultar los ítems del carrito

**Given** que existe un cliente con dos o más ítems en su carrito  
**When** se consulta `GET /carrito/{idCliente}`  
**Then** la API responde `200 OK` con el DTO del carrito y la lista de ítems  
**And** cada ítem contiene su ID y el DTO de la película asociada  
**And** la cantidad se representa mediante ítems repetidos; el DTO no tiene campos de cantidad, precio unitario ni subtotal por ítem

## Escenario: Consultar el total del carrito

**Given** que el carrito contiene ítems de películas con precios conocidos  
**When** se consulta `GET /carrito/{idCliente}/total`  
**Then** la API responde `200 OK` con la suma del precio de cada ítem

## Escenario: Consultar cantidad de ítems

**Given** que el carrito contiene varios ítems, incluidos ítems de la misma película  
**When** se consulta `GET /carrito/{idCliente}/cantidad`  
**Then** la API responde `200 OK` con el número total de ítems del carrito

## Escenario: Consultar un carrito vacío

**Given** que el cliente existe y su carrito no contiene ítems  
**When** se consultan el carrito, su cantidad y su total  
**Then** el carrito devuelve una lista vacía, la cantidad es `0` y el total es `0.0`

## Escenario: Consultar el carrito de un cliente inexistente

**Given** que no existe el cliente indicado  
**When** se consulta `GET /carrito/{idCliente}`  
**Then** la API responde `404 Not Found` por `NoSuchElementException`

## Escenario: Consultar cantidad y total para un cliente inexistente

**Given** que no existe el cliente indicado  
**When** se consultan `GET /carrito/{idCliente}/cantidad` y `GET /carrito/{idCliente}/total`  
**Then** la API responde `200 OK` con `0` y `0.0`, respectivamente, según el comportamiento actual del servicio

## Escenario: Verificar descuentos en el total

**Given** que hay descuentos definidos en el sistema  
**When** se consulta el total del carrito  
**Then** el total se calcula sin aplicar descuentos, porque el cálculo actual suma el precio de cada ítem y no consulta descuentos
