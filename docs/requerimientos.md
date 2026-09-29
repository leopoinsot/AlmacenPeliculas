## Requerimientos

1. Cuando ingresamos al sitio web de venta de películas, la home deberá listar el catálogo de películas, de la más nueva
   agregada a la más vieja. Cada ítem del listado presentará el título, la fecha de salida a la venta, el precio, el o
   los directores, los actores y una imagen pequeña.
2. El usuario, haciendo click sobre la película, podrá acceder a un detalle. En el detalle se podrán ver los siguientes
   datos: condición (nuevo o usado), el título, directores, precio, formato (DVD, Blue Ray, etc), género, resumen o
   sinopsis, actores, una imágen ampliada, fecha de salida, Rating (5 estrellas) y un detalle de cada voto de cada
   cliente con su comentario.
3. Existen dos tipos de usuarios: **Clientes**, quienes compran películas y **administradores**, quienes mantienen
   actualizado el catálogo de películas.
4. Una vez que un Cliente ingresa con usuario y clave, en el detalle de cada película, habrá un botón para agregar al
   carrito de compras. Además, podrá acceder al detalle del carrito de compras, donde verá cada producto que tiene
   agregado y el total. También podrá quitar productos del carrito. Finalmente, desde aquí se podrá proceder con la
   compra.
5. Cada compra debe dejar un registro que incluye la fecha de la transacción, el cliente y los productos comprados. El
   cliente puede acceder a su historial de compras.
6. El administrador debe poder especificar descuentos que serán anunciados en el sitio web. La carga de un descuento
   será para un rango de fecha y el monto a descontar del total comprado.
7. Con cada compra, el cliente recibe un email con el detalle. Más adelante se podrá extender el sistema a recibir el
   detalle por Whatsapp.
8. El cliente puede votar/rankear una película, esto es, asignarle una calificación de 1 a 5 estrellas, donde 1 es mala
   y 5 excelente. Junto con su voto debe dejar un comentario sobre la película. Un cliente no puede votar/rankear dos
   veces una misma película.
9. Un administrador podrá acceder al catálogo para agregar nuevas películas, descuentos en compras y/o modificar
   películas.

## Requerimientos Funcionales

| ID   | Requerimiento             | Descripción                                                                                                                                                                                           | Requerido Para |
|------|---------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------------|
| RF1  | Listado de catálogo       | La home muestra el catálogo ordenado desde la película más nueva a la más vieja. Incluye título, fecha de salida, precio, directores, actores e imagen pequeña.                                       | Cursar         |
| RF2  | Detalle de película       | Al seleccionar una película se muestran: condición, título, directores, precio, formato, género, sinopsis, actores, imagen ampliada, fecha de salida, rating promedio y detalle de votos/comentarios. | Cursar         |
| RF3  | Tipos de usuario          | Existen dos tipos: Cliente (compra películas) y Administrador (gestiona catálogo y descuentos).                                                                                                       | Cursar         |
| RF4  | Login de cliente/adm      | El cliente y el administrador pueden iniciar sesión con usuario y clave.                                                                                                                              | Cursar         |
| RF5  | Agregar al carrito        | En el detalle de la película, el cliente autenticado puede agregar un ítem al carrito.                                                                                                                | Cursar         |
| RF6  | Gestión del carrito       | El cliente puede ver el carrito, quitar productos y ver el total acumulado.                                                                                                                           | Cursar         |
| RF7  | Realizar compra           | Desde el carrito, el cliente puede realizar la compra. Incorporar los descuentos en los casos que hubiera.                                                                                            | Cursar         |
| RF8  | Registro de compra        | Cada compra registra fecha, cliente y productos adquiridos.                                                                                                                                           | Final          |
| RF9  | Historial de compras      | El cliente puede ver su historial de compras.                                                                                                                                                         | Final          |
| RF10 | Envío de email de compra  | Cada compra envía un email con el detalle.                                                                                                                                                            | Final          |
| RF11 | Rating de películas       | Un cliente puede votar una película (1 a 5 estrellas) con un comentario. No puede votar la misma más de una vez.                                                                                      | Final          |
| RF12 | ABM películas             | Un administrador puede agregar y modificar películas del catálogo.                                                                                                                                    | Final          |
| RF13 | Gestión de descuentos     | El administrador puede crear descuentos con rango de fecha y monto a descontar del total.                                                                                                             | Final          |
| RF14 | Publicación de descuentos | Los descuentos se muestran en el sitio.                                                                                                                                                               | Final          |
| RF15 | Control de Stock          | Se debe garantizar que no se vendan películas si no hay stock (control de concurrencia, pesimista o optimista).                                                                                       | Final          |

## Requerimientos Técnicos (No Funcionales)

| ID   | Requerimiento                  | Descripción                                                                                                                                                                   | Requerido Para |
|------|--------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------------|
| RT1  | Arquitectura de microservicios | El sistema debe implementarse siguiendo arquitectura de microservicios.                                                                                                       | Cursar         |
| RT2  | Integración por RabbitMQ       | Los microservicios deben comunicarse asíncronamente mediante RabbitMQ.                                                                                                        | Cursar         |
| RT3  | Tests automatizados            | Cada vertical debe incluir tests automatizados.                                                                                                                               | Final          |
| RT4  | Cobertura alta                 | Alcanzar al menos 90% de cobertura en cada microservicio.                                                                                                                     | Final          |
| RT5  | CI                             | Utilizar una herramienta de CI que ejecute los tests.                                                                                                                         | Final          |
| RT6  | Front-end monolítico           | El front-end se implementa como una aplicación monolítica.                                                                                                                    | Cursar         |
| RT7  | Autenticación                  | Utilizar Keycloak para la gestión de seguridad.                                                                                                                               | Cursar         |
| RT8  | Notificaciones                 | Notificaciones debe ser un vertical específico al cual le llegan eventos para enviar emails cuando se realizan las compras.                                                   | Final          |
| RT9  | Documentación                  | Cada vertical implementado debe tener una pequeña documentación con su descripción de propósito. Qué servicios expone vía HTTP y que eventos pública o consume. Diagramas C4. | Final          |
| RT10 | NoSQL                          | El registro/historial de compras debe estar implementado en una base de datos NoSQL basada en documentos.                                                                     | Final          |

## Organización en Sprints y Entregables Obligatorios

A fin de organizar el desarrollo del sistema a lo largo del cuatrimestre, este trabajo práctico se implementará
siguiendo una metodología iterativa e incremental, estructurada en sprints de 3 semanas.

A continuación se presenta una organización aproximada de los correspondientes entregables de cada sprint. El equipo
puede acomodar ésta organización si lo cree conveniente. Cada sprint finaliza con una demo/presentación del equipo sobre
lo construido/trabajado.

### Sprint 0 – Arquitectura, Setup y Organización del Proyecto.

Establecer la arquitectura del sistema y organización del proyecto en equipo.

#### Entregables

- Arquitectura a nivel contenedores según el modelo C4 (RT-1).
- Bases de datos a utilizar, y organización. Una BD por vertical o un esquema por vertical.
- Backlog del proyecto en historias y tareas basadas en los requerimientos funcionales y técnicos del sistema a
  construir.
- Configuración y setup de los repositorios (verticales y frontend) de código fuente tanto local como remoto en github o
  gitlab. Deben estar con acceso público.
- Confirmación de que el formato del código fuente a utilizar sea el mismo dentro del equipo.

### Sprint 1 - Catálogo, Detalle y CRUD básico

Implementar la primera funcionalidad visible del sistema: navegar películas y administrarlas. El sprint se enfoca en los
RF básicos de la cursada y en implementar la estructura mínima de microservicios con persistencia.

#### Entregables

- RF-1 - Listado del catálogo
- RF-2 - Detalle de película
- RF-12 - ABM de películas (alta y modificación básica)
    - Estos RFs se continuarán y completarán en Sprints posteriores, especialmente RF-12 que puede requerir
      refinamientos.
- RT-3 - Tests automatizados (capa modelo y servicio web)
- RT-6 - Front-end (home, catálogo de películas, detalle y CRUD). Sin autenticación.
- RT-9 - Documentación inicial de lo construído.

### Sprint 2 - Carrito, Compras y Autenticación

Introducir el flujo de compra en su forma básica, incorporar la autenticación del cliente y avanzar en la integración
frontend-backend.

#### Entregables

- RF-3 - Tipos de usuario (Cliente / Administrador)
- RF-4 - Login de cliente/administrador
- RF-5 - Agregar al carrito
- RF-6 - Gestión del carrito
- RF-7 - Realizar compra (sin descuentos aún)
    - RF-7 continuará en Sprint 3, donde se incorporan descuentos.
- RT-7 - Autenticación con Keycloak. Setup y configuración de Keycloak como vertical.
- RT-3 - Tests automatizados (extensión de pruebas del flujo de compra)
- RT-6 - Front-end monolítico (carrito + login + compra básica)

### Sprint 3 - Integración Asíncrona de Microservicios (verticales)

Incorporar comunicación asincrónica mediante RabbitMQ. Este sprint cierra todo lo obligatorio para la regularidad.

#### Entregables

- RF-1, RF-2 y RF-12 - Catálogo y ABM completos
- RF-7 - Compra con descuentos
- RF-13 - Gestión de descuentos
- RF-14 - Publicación de descuentos
- RT-2 - Integración asincrónica con RabbitMQ
    - Dependiendo de la arquitectura definida, eventualmente los verticales podrían emitir y estar a atentos a eventos
      como: “NuevaPelicula”, “ModificacionPelicula”, “NuevaCompra”, “NuevoUsuario”, “ModificacionUsuario”.
- RT-6 - Front-end monolítico (Incorporar los descuentos en la compra)

### Sprint 4 - Requerido para Examen Final

Completar los requerimientos funcionales y técnicos del proyecto. Cada integrante tendrá asignado por el equipo docente
ciertas historias/requerimientos a presentar para el final.

#### Entregables

- RT-3 - Tests automatizados (completitud por vertical).
- RT-4 - Verificación total de cobertura.
- RF-8 - Registro de compra
- RF-9 - Historial de compras
    - RT-10 - NoSQL para historial de compras
- RF-11 - Rating de películas
- RF-15 - Control de stock (concurrencia)
- RT-5 - CI (integración continua) ejecutando tests
- RT-8 - Vertical Notificaciones (email)
- RF-10 - Envío de email de compra
- RT-9 - Documentación final completa (C4 + APIs + eventos)