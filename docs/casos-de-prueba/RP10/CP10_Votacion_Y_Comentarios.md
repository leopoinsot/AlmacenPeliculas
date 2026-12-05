# CP10: Votación y comentarios de películas

## Caso 10.1: Registrar valoraciones en los límites válidos

**Precondiciones**
- La película `42` existe.
- Los clientes A y B están autenticados y ninguno ha votado la película.

**Datos de entrada**
- A: `{"estrellas":1,"comentario":"No me gustó"}`
- B: `{"estrellas":5,"comentario":"Excelente"}`

**Pasos**
1. Enviar cada solicitud a `POST /ratings/peliculas/42` usando el token correspondiente.
2. Consultar `GET /ratings/peliculas/42`.
3. Consultar `GET /peliculas/42` hasta que se actualice la proyección de catálogo.

**Resultado esperado**
- Cada POST responde `201 Created` y devuelve el voto creado.
- El listado contiene ambas valoraciones; el promedio es 3 y la cantidad es 2.
- El detalle del catálogo refleja el mismo promedio y cantidad después de procesarse el evento.

## Caso 10.2: Rechazar el voto duplicado del mismo cliente

**Precondiciones**
- A ya registró 4 estrellas y el comentario "Buena" para la película `42`.

**Datos de entrada**
- Repetir `POST /ratings/peliculas/42` como A con `{"estrellas":2,"comentario":"Cambio de opinión"}`.

**Pasos**
1. Enviar nuevamente el voto con el mismo token y película.
2. Consultar el listado de la película.

**Resultado esperado**
- El POST responde `409 Conflict`.
- Se conserva el voto original de 4 estrellas y no se agrega ni publica un segundo voto.

## Caso 10.3: Rechazar estrellas fuera del rango

**Precondiciones**
- A está autenticado y no ha votado la película `42`.

**Datos de entrada**
- Probar, por separado, `{"estrellas":0,"comentario":"Inválido"}` y `{"estrellas":6,"comentario":"Inválido"}`.

**Pasos**
1. Enviar cada solicitud a `POST /ratings/peliculas/42`.
2. Consultar el listado después de cada intento.

**Resultado esperado**
- Cada solicitud responde `400 Bad Request`.
- No se crea ninguna valoración ni evento para esos intentos.

## Caso 10.4: Dos solicitudes concurrentes del mismo cliente

**Precondiciones**
- A no ha votado la película `42`.

**Datos de entrada**
- Enviar en paralelo dos POST con valores diferentes para `peliculaId=42` y la identidad A.

**Pasos**
1. Lanzar las dos solicitudes simultáneamente.
2. Consultar el listado resultante.

**Resultado esperado**
- Exactamente una solicitud responde `201 Created` y la otra `409 Conflict`.
- Existe un solo voto para la combinación cliente/película.
