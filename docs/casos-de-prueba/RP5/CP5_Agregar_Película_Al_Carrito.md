# CP5: Agregar película al carrito

## Escenario: Agregar una película con stock disponible

**Given** que existe un cliente y una película cuyo stock es al menos `1`  
**When** el cliente autenticado envía `POST /carrito/agregar/{idPelicula}`  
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

## Escenario: Verificar autenticación y perfil del cliente

**Given** que la solicitud llega a `POST /carrito/agregar/{idPelicula}`  
**When** se invoca el endpoint sin un access token válido con rol `carrito:cliente`  
**Then** la API responde `401 Unauthorized` o `403 Forbidden` sin modificar ningún carrito  
**And** el carrito se resuelve desde el `sub` del token, nunca desde un ID de cliente recibido por URL

## Escenario: Rechazar un token sin datos de perfil requeridos

**Given** que el token autenticado no contiene `email`, `given_name` o `family_name`  
**When** el cliente solicita por primera vez su carrito  
**Then** la API responde `403 Forbidden` y no crea un perfil incompleto
