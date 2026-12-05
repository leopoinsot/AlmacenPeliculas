# RP2: Detalle de película

**Historia de usuario:** HU-02: Ver detalle de una película

## Descripción

Validar que el detalle presente todos los datos definidos por RF-2, el promedio de valoraciones de 1 a 5 estrellas y el listado completo de votos/comentarios. Si la película aún no tiene valoraciones, el detalle debe representar el promedio y la cantidad en cero y mostrar un estado vacío para el listado.

## Alcance y datos

- APIs: `GET /peliculas/{id}` y `GET /ratings/peliculas/{id}`.
- Preparar una película con todos sus datos y dos valoraciones conocidas; preparar también una película sin valoraciones y un identificador inexistente.
- Comparar el promedio del detalle con las estrellas registradas y verificar que cada comentario corresponda a su valoración.

## Criterios de aceptación de prueba

- Se presentan condición, título, directores, precio, formato, género, sinopsis, actores, imagen ampliada y fecha de salida.
- El promedio y la cantidad coinciden con las valoraciones de la película; el listado incluye estrellas y comentarios.
- Sin valoraciones se responde correctamente, con promedio/cantidad en cero y lista vacía.
- Un identificador inexistente responde `404 Not Found`.
