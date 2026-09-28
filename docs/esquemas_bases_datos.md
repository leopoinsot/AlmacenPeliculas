# Esquemas de Bases de Datos

## 1. BD Peliculas (H2, relacional)

```mermaid
erDiagram
    ACTOR ||--o{ PELICULA_ACTOR: participa
    PELICULA ||--o{ PELICULA_ACTOR: tiene
    PELICULA ||--o{ PELICULA_DIRECTOR: tiene
    DIRECTOR ||--o{ PELICULA_DIRECTOR: dirige

    PELICULA {
        BIGINT id PK
        VARCHAR_200 titulo
        DATE fecha_salida
        DECIMAL_10_2 precio
        VARCHAR_20 formato
        VARCHAR_50 genero
        TEXT sinopsis
        VARCHAR_10 condicion
        VARCHAR_500 imagen_chica
        VARCHAR_500 imagen_grande
        INT stock
        DECIMAL_2_1 rating_promedio
        BIGINT version
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }
    ACTOR {
        BIGINT id PK
        VARCHAR_150 nombre UK
    }
    DIRECTOR {
        BIGINT id PK
        VARCHAR_150 nombre UK
    }
    PELICULA_ACTOR {
        BIGINT pelicula_id FK
        BIGINT actor_id FK
    }
    PELICULA_DIRECTOR {
        BIGINT pelicula_id FK
        BIGINT director_id FK
    }
```