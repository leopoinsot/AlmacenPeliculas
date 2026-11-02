# CP2: Consulta del detalle de película

## Escenario: Consultar una película existente

**Given** que existe una película con identificador `1`  
**When** se consulta `GET /peliculas/1`  
**Then** la API responde `200 OK` con su DTO  
**And** el DTO contiene los campos de película definidos, incluidos condición, título, directores, precio, formato, género, sinopsis, imágenes y fecha de salida

## Escenario: Consultar una película inexistente

**Given** que no existe una película con identificador `99`  
**When** se consulta `GET /peliculas/99`  
**Then** la API responde `404 Not Found`  
**And** el cuerpo del error indica que no existe una película con ese identificador

