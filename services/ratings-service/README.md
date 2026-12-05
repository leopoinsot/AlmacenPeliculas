# ratings-service

## Propósito

Vertical dueño de los votos y comentarios de películas. Impide más de una valoración por cliente y película; Catálogo proyecta el promedio y la cantidad.

## Persistencia propia

Base relacional propia mediante JPA (H2 por defecto en configuración local, configurable con `RATINGS_DB_URL`). Guarda valoraciones únicas y eventos pendientes de publicación en Outbox.

## Endpoints HTTP

| Método | Ruta | Uso |
|---|---|---|
| `POST` | `/ratings/peliculas/{peliculaId}` | Registrar valoración de cliente autenticado |
| `GET` | `/ratings/peliculas/{peliculaId}` | Listar valoraciones de una película |

Una segunda valoración del mismo cliente y película responde `409 Conflict`.

## Eventos RabbitMQ

Exchange de dominio: `almacen.eventos` (`topic`).

- **Publica:** `ratings.rating.creado` mediante Outbox, con identificador de valoración, película y estrellas.
- **Consume:** ninguno.
