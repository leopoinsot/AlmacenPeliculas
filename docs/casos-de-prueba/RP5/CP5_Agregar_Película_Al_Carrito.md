# CP5: Agregar película al carrito

## Escenario: Agregar una película con stock disponible

**Given** que existe un cliente y una película cuyo stock es al menos `1`  
**When** se envía `POST /carrito/{idCliente}/agregar/{idPelicula}`  
**Then** la API responde `201 Created`  
**And** se agrega un ítem al carrito del cliente

## Escenario: Agregar varias unidades hasta el límite del stock

**Given** que una película tiene stock `2` y el cliente aún no la agregó al carrito  
**When** el cliente agrega la misma película dos veces  
**Then** se crean dos ítems independientes para esa película en el carrito  
**And** ambos ítems representan la cantidad disponible sin que el stock global se reduzca al agregar

## Escenario: Rechazar una unidad por encima del stock

**Given** que una película tiene stock `1` y ya existe un ítem de esa película en el carrito  
**When** se intenta agregar otra unidad  
**Then** se lanza `IllegalStateException` y el ítem no se agrega  
**And** el manejador genérico actual responde `500 Internal Server Error`

## Escenario: Agregar una película inexistente

**Given** que el identificador de película no existe  
**When** se envía la solicitud de agregar al carrito  
**Then** se lanza `NoSuchElementException`  
**And** la API responde `404 Not Found`

## Escenario: Agregar al carrito de un cliente inexistente

**Given** que el identificador de cliente no existe  
**When** se envía la solicitud de agregar al carrito  
**Then** se lanza `NoSuchElementException`  
**And** la API responde `404 Not Found`

## Escenario: Verificar autenticación del cliente

**Given** que la solicitud llega a `POST /carrito/{idCliente}/agregar/{idPelicula}`  
**When** se invoca el endpoint sin credenciales de autenticación  
**Then** el controlador no exige autenticación ni valida la identidad asociada al ID de cliente, porque no hay configuración de seguridad en el código revisado
