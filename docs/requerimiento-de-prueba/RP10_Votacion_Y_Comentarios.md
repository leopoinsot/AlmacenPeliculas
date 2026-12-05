# RP10: Votación y comentarios de películas

**Historia de usuario:** HU-15: Votar y comentar una película

## Descripción

Validar la creación de valoraciones de 1 a 5 estrellas con comentario, la consulta del listado y la unicidad por combinación de cliente y película. Una segunda creación debe responder `409 Conflict`, incluso ante solicitudes concurrentes.

## Alcance y datos

- API: `POST /ratings/peliculas/{peliculaId}` y `GET /ratings/peliculas/{peliculaId}`.
- Usar dos clientes autenticados y una película existente.
- Datos válidos: `{"estrellas":5,"comentario":"Excelente película"}`; datos límite: 1 y 5; inválidos: 0 y 6.

## Criterios de aceptación de prueba

- Una valoración válida responde `201 Created`, conserva estrellas y comentario y aparece en la consulta.
- La segunda valoración del mismo `sub` para la misma película responde `409 Conflict`, sin sobrescribir el voto inicial.
- Dos clientes distintos pueden votar la misma película.
- El promedio y la cantidad proyectados en el detalle del catálogo se actualizan sin duplicar eventos.
- Las estrellas fuera del rango se rechazan con `400 Bad Request` y no producen un registro.
