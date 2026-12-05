# descuentos-service

## Propósito

Vertical dueño de la administración y consulta de descuentos por película, incluyendo monto fijo, fechas de vigencia y estado de publicación.

## Persistencia propia

Base relacional propia mediante JPA (H2 por defecto en configuración local, configurable con `DESCUENTOS_DB_URL`). Conserva los descuentos en su propio almacenamiento.

## Endpoints HTTP

| Método | Ruta | Uso |
|---|---|---|
| `GET` | `/descuentos` | Listar descuentos |
| `POST` | `/descuentos` | Crear descuento |
| `PUT` | `/descuentos/{id}` | Modificar descuento |
| `DELETE` | `/descuentos/{id}` | Eliminar descuento |
| `GET` | `/descuentos/vigentes?peliculaIds={id,...}` | Consultar descuentos publicados vigentes para películas |

## Eventos RabbitMQ

- **Publica:** ninguno.
- **Consume:** ninguno.
