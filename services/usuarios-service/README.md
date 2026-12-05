# usuarios-service

## Propósito

Vertical dueño del perfil local del cliente asociado a la identidad del proveedor OIDC mediante el claim `sub`.

## Persistencia propia

Base relacional propia mediante JPA (H2 por defecto en configuración local, configurable con `USUARIOS_DB_URL`). Guarda los perfiles de aplicación; la identidad y autenticación son responsabilidad de Keycloak.

## Endpoints HTTP

| Método | Ruta | Uso |
|---|---|---|
| `GET` | `/usuarios/me` | Consultar o resolver el perfil del usuario autenticado |

## Eventos RabbitMQ

- **Publica:** ninguno.
- **Consume:** ninguno.
