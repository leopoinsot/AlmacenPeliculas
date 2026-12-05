# carrito-service

## Propósito

Vertical dueño del carrito del cliente autenticado. Mantiene una proyección local del catálogo para mostrar y validar los productos del carrito; Catálogo conserva la autoridad sobre precios y stock.

## Persistencia propia

Base relacional propia mediante JPA (H2 por defecto en configuración local, configurable con `CARRITO_DB_URL`). Guarda carritos, ítems, proyección de catálogo y eventos procesados.

## Endpoints HTTP

| Método | Ruta | Uso |
|---|---|---|
| `POST` | `/carrito/agregar/{idPelicula}` | Agregar película al carrito |
| `GET` | `/carrito` | Consultar carrito |
| `GET` | `/carrito/checkout` | Consultar carrito para checkout |
| `DELETE` | `/carrito/items/{idItemCarrito}` | Quitar ítem |
| `GET` | `/carrito/cantidad` | Consultar cantidad de productos |
| `GET` | `/carrito/total` | Consultar total |
| `DELETE` | `/carrito/checkout` | Vaciar carrito tras checkout |

Las rutas de carrito requieren autenticación; el carrito se resuelve a partir del `sub` del JWT.

## Eventos RabbitMQ

Exchange de dominio: `almacen.eventos` (`topic`).

- **Consume:** `catalogo.pelicula.creada`, `catalogo.pelicula.actualizada`, `catalogo.pelicula.eliminada` y `catalogo.stock.actualizado`, para mantener su proyección de lectura.
- **Publica:** ninguno.
