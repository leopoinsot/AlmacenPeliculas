# CP3: ABM de películas, actores y directores

## Escenario: Crear una película con asociaciones nuevas

**Given** que el payload contiene un título y datos válidos de película, con actores y directores nuevos identificados por nombre  
**When** se envía `POST /peliculas`  
**Then** la API responde `201 Created` con el DTO de la película creada  
**And** se crean las asociaciones de actor y director que no existían  
**And** el stock resultante es `1`, dado que el servicio asigna ese valor al crear y no utiliza el stock recibido

## Escenario: Crear una película usando actores y directores existentes

**Given** que los actores y directores referenciados por ID ya existen  
**When** se envía `POST /peliculas` con sus IDs y nombres  
**Then** se asocian las entidades existentes sin crear duplicados por nombre

## Escenario: Resolver una asociación por nombre si el ID no existe

**Given** que el payload de una película contiene un ID de actor o director inexistente y un nombre válido  
**When** se crea la película  
**Then** el servicio busca una entidad existente por nombre  
**And** si tampoco existe por nombre, crea la entidad y la asocia

## Escenario: Ignorar asociaciones nulas o sin nombre

**Given** que las listas de actores o directores son nulas o incluyen entradas nulas o sin nombre  
**When** se crea la película  
**Then** esas asociaciones se omiten y el servicio continúa procesando las asociaciones válidas

## Escenario: Crear una película sin título

**Given** que el DTO no contiene título  
**When** se envía `POST /peliculas`  
**Then** la persistencia rechaza el valor porque la columna `titulo` no permite nulos  
**And** no se espera un error de validación `400` con detalle de campo, ya que el DTO no declara validaciones Bean Validation y el controlador no usa `@Valid`

## Escenario: Eliminar una película existente

**Given** que existe una película con identificador `1`  
**When** se envía `DELETE /peliculas/1`  
**Then** la API responde `204 No Content`  
**And** la película se elimina

## Escenario: Eliminar una película inexistente

**Given** que no existe una película con identificador `99`  
**When** se envía `DELETE /peliculas/99`  
**Then** la API responde `404 Not Found` con un mensaje de película inexistente

## Escenario: Gestionar actores y directores

**Given** que se envía un nombre de actor o director  
**When** se llama al endpoint de creación correspondiente bajo `/peliculas/actores` o `/peliculas/directores`  
**Then** la API responde `201 Created` con la entidad creada

## Escenario: Eliminar un actor o director inexistente

**Given** que no existe el actor o director indicado  
**When** se llama al endpoint `DELETE` correspondiente con ese ID  
**Then** la API responde `404 Not Found` por `NoSuchElementException`
