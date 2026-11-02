# CP1: Listado paginado del catálogo

## Escenario: Obtener una página del catálogo ordenada por fecha descendente

**Given** que hay películas guardadas con diferentes fechas de salida  
**When** se consulta `GET /peliculas?page=0`  
**Then** la API responde `200 OK` con una lista de hasta 20 películas  
**And** las películas están ordenadas por `fechaSalida` descendente  
**And** cada DTO incluye los campos disponibles del catálogo, como título, fecha, precio, actores, directores e imágenes

## Escenario: Consultar una página válida posterior

**Given** que hay películas suficientes para más de una página  
**When** se consulta `GET /peliculas?page=1`  
**Then** la API responde `200 OK` con los elementos de esa página  
**And** no se exceden 20 elementos en la página

## Escenario: Consultar una página sin resultados

**Given** que la página solicitada no contiene películas  
**When** se consulta `GET /peliculas?page=99`  
**Then** la API responde `200 OK` con una lista vacía

## Escenario: Rechazar un número de página negativo

**Given** que el controlador recibe un número de página negativo  
**When** se consulta `GET /peliculas?page=-1`  
**Then** la API responde `400 Bad Request`  
**And** no consulta el servicio de películas
