# CP2: Consulta del detalle de película

## Caso 2.1: Consultar el detalle completo con valoraciones

**Precondiciones**
- Existe la película `1` con condición, título, directores, precio, formato, género, sinopsis, actores, imágenes y fecha de salida conocidos.
- Tiene dos valoraciones: 5 estrellas con comentario "Excelente" y 3 estrellas con comentario "Buena".

**Datos de entrada**
- `GET /peliculas/1`
- `GET /ratings/peliculas/1`

**Pasos**
1. Consultar el detalle de la película.
2. Consultar el listado de valoraciones asociado al mismo ID.
3. Abrir el detalle en el sitio y comparar los datos presentados con ambas respuestas.

**Resultado esperado**
- Ambas APIs responden `200 OK`.
- El DTO presenta todos los campos indicados en RF-2.
- El promedio es 4, la cantidad es 2 y el listado contiene ambas estrellas y comentarios, sin asociar una valoración a otra película.

## Caso 2.2: Película sin votos

**Precondiciones**
- Existe la película `2` y no hay valoraciones registradas para ella.

**Datos de entrada**
- `GET /peliculas/2`
- `GET /ratings/peliculas/2`

**Pasos**
1. Consultar el detalle y el listado de valoraciones.

**Resultado esperado**
- Ambas APIs responden `200 OK`.
- El detalle informa promedio `0` y cantidad `0`; la lista es `[]` y la interfaz comunica que todavía no hay valoraciones.

## Caso 2.3: Película inexistente

**Precondiciones**
- No existe la película `99`.

**Datos de entrada**
- `GET /peliculas/99`

**Pasos**
1. Consultar el detalle de la película `99`.

**Resultado esperado**
- La API responde `404 Not Found`.
- El error identifica que no existe una película con ese identificador.
