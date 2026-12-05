# catalogo-service

## Propósito

Vertical dueño del catálogo de películas, actores y directores; administra el stock y expone el detalle y las valoraciones agregadas para consulta.

## Persistencia propia

Base relacional propia mediante JPA (H2 por defecto en configuración local, configurable con `CATALOGO_DB_URL`). Conserva películas, entidades asociadas, reservas de stock, versiones de proyección y Outbox.

## Endpoints HTTP

| Método | Ruta | Uso |
|---|---|---|
| `GET` | `/peliculas?page={page}` | Listado paginado |
| `GET` | `/peliculas/{id}` | Detalle de película |
| `POST` | `/peliculas` | Alta de película |
| `PUT` | `/peliculas/{id}` | Modificación de película |
| `DELETE` | `/peliculas/{id}` | Baja de película |
| `POST` | `/peliculas/stock/descontar` | Descuento directo de stock |
| `GET` | `/peliculas/actores` | Listado de actores |
| `POST` | `/peliculas/actores` | Alta de actor |
| `DELETE` | `/peliculas/actores/{id}` | Baja de actor |
| `GET` | `/peliculas/directores` | Listado de directores |
| `POST` | `/peliculas/directores` | Alta de director |
| `DELETE` | `/peliculas/directores/{id}` | Baja de director |
| `POST` | `/stock/reservas` | Reserva atómica de unidades |
| `POST` | `/stock/reservas/{checkoutId}/confirmar` | Confirmación de reserva |
| `POST` | `/stock/reservas/{checkoutId}/liberar` | Liberación de reserva |
| `GET` | `/stock/reservas/{checkoutId}` | Consulta de reserva |

## Eventos RabbitMQ

Exchange de dominio: `almacen.eventos` (`topic`).

- **Publica:** `catalogo.pelicula.creada`, `catalogo.pelicula.actualizada`, `catalogo.pelicula.eliminada` y `catalogo.stock.actualizado`, mediante Outbox.
- **Consume:** `ratings.rating.creado` para actualizar idempotentemente el promedio y la cantidad de valoraciones.
