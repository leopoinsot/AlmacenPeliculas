# RP12: Publicación de descuentos

**Historia de usuario:** HU-17: Publicar descuentos en el sitio web

## Descripción

Validar que las promociones se consulten para las películas solicitadas y solo se publiquen cuando su estado sea verdadero y la fecha actual esté dentro del rango, incluidos sus extremos.

## Alcance y datos

- API de consulta: `GET /descuentos/vigentes?peliculaIds={id}`.
- Preparar descuentos publicados vigentes, no publicados, con fecha de inicio futura, vencidos y un descuento asociado a otra película.
- El monto mostrado debe ser el configurado y la promoción debe mantener película y período correctos.

## Criterios de aceptación de prueba

- Se incluyen descuentos publicados con `fechaInicio <= ahora <= fechaFin` para los IDs solicitados.
- Se excluyen promociones no publicadas, futuras, vencidas o asociadas a otros IDs.
- Un ID ausente, no positivo o más de 100 IDs responde `400 Bad Request`.
- La respuesta vacía, cuando no hay promociones elegibles, es `200 OK` con `[]`.
