# El Almacén de Películas Online

Aplicación de venta de películas online, desarrollada a lo largo del cuatrimestre con **arquitectura de
microservicios** pensado desde el lado de Backend. Los clientes pueden explorar el catálogo, comprar películas y
calificarlas; los
administradores
mantienen actualizado el catálogo y las promociones.

## Stack tecnológico

| **Capa**                       | **Tecnología**                                           |
|--------------------------------|----------------------------------------------------------|
| **Front-end**                  | React (SPA monolítica)                                   |
| **Back-end**                   | Spring Boot (microservicios)                             |
| **Persistencia**               | H2/MySQL (relacional, por servicio) · NoSQL (documental) |
| **Mensajería asíncrona**       | RabbitMQ                                                 |
| **Autenticación/Autorización** | Keycloak (OIDC)                                          |
| **Tests**                      | JUnit · Mockito                                          |
| **Metodología**                | Scrum                                                    |

## Dependencias en Frontend

* **Vite:** 8.3.0
* **React:** 19.2.18
* **Oxlint:** 1.81.0
* **ViteJS / Plugin React:** 6.1.1
* **react-dom:** 19.2.8
* **react-hook-form:** 7.88.0
* **react-router-dom:** 7.18.3
* **tailwindcss**: 4.3.3
* **tailwindcss/vite**: 4.3.3

## Dependencias en Backend

| **Dependencias**             | **Nombre**                                              | **Versión** |
|------------------------------|---------------------------------------------------------|-------------|
| **JDK**                      | Oracle OpenJDK                                          | 26.0.1      |
| **Base de datos en memoria** | H2                                                      | runtime     |
| **Base de datos en disco**   | MySQL                                                   | runtime     |
| **Documentación**            | Swagger (Springdoc Openapi MVC)                         | 3.1.0       |
| **Dependencias Spring**      | Spring Boot Starter (WebMVC, Data, JPA)                 | 4.1.0       |
| **Reporte de cobertura**     | JaCoCo                                                  | 0.8.15      |
| **Autenticación**            | Jason Web Token                                         | 0.13.0      |
| **Testing**                  | JUnit Jupyter (Dependencia de Spring Boot Starter Test) | 6.0.3       |

## Arquitectura

El sistema se pensó dividido en 7 microservicios, cada uno dueño exclusivo de su base de datos, comunicados de forma
síncrona (REST) cuando se necesita consistencia inmediata y de forma asíncrona (RabbitMQ) para efectos secundarios que
toleran demora. Pueden cambiar los microservicios en el diseño conforme avance el proyecto.

| Microservicio    | Responsabilidad                                        | Puerto |
|------------------|--------------------------------------------------------|--------|
| `peliculas`      | ABM de películas, listado, detalle, búsqueda, stock    | 8081   |
| `usuarios`       | Perfil de cliente/administrador                        | 8082   |
| `carrito`        | Carrito de compras                                     | 8083   |
| `compras`        | Confirmación de compra, historial                      | 8084   |
| `ratings`        | Votos y comentarios de películas                       | 8085   |
| `descuentos`     | Promociones por rango de fechas                        | 8086   |
| `notificaciones` | Envío de emails de compra (solo consumidor de eventos) | 8087   |

