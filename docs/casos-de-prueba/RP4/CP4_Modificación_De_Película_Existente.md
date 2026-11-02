# CP4: Modificación de película existente

## Escenario: Actualizar todos los campos gestionados por el servicio

**Given** que existe una película con identificador `1`  
**When** se envía `PUT /peliculas/1` con un DTO actualizado  
**Then** la API responde `200 OK` con la película actualizada  
**And** el servicio actualiza los campos del DTO, incluidas asociaciones, imágenes, precio y stock

## Escenario: No cambiar el identificador durante la actualización

**Given** que existe una película con identificador `1` y el DTO de actualización contiene otro `idPelicula`  
**When** se envía `PUT /peliculas/1`  
**Then** se actualiza la película encontrada por el ID de la ruta  
**And** el ID del DTO no cambia el identificador de la entidad

## Escenario: Actualizar una película inexistente

**Given** que no existe una película con identificador `99`  
**When** se envía `PUT /peliculas/99` con un DTO válido  
**Then** el servicio lanza `PeliculaNotFoundException`  
**And** la API responde `404 Not Found` sin guardar cambios

## Escenario: Actualizar sin título

**Given** que existe una película y el DTO de actualización no contiene título  
**When** se envía `PUT /peliculas/1`  
**Then** la persistencia rechaza el valor por la restricción no nula de la columna `titulo`  
**And** no se espera un error `400` de validación de campo porque el DTO no define anotaciones de validación
