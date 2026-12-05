# HU-02: Ver detalle de una película

**Como:** cliente del sitio web  
**Necesito:** visualizar el detalle de una película seleccionada.  
**Para:** poder consultar toda la información disponible sobre la película antes de realizar una compra.

**Cubre:** RF2  
**Prioridad:** Cursar  
**SP:** 5

## Criterios de aceptación

### Escenario: consultar el detalle completo de una película

**Given** que existe una película con condición, título, directores, precio, formato, género, sinopsis, actores, imágenes y fecha de salida  
**When** el cliente selecciona la película en el catálogo  
**Then** se muestran todos esos datos en el detalle  
**And** se muestra el promedio de valoraciones en una escala de 1 a 5 estrellas  
**And** se muestra cada voto con sus estrellas y comentario

### Escenario: película sin valoraciones

**Given** que existe una película sin votos registrados  
**When** el cliente consulta su detalle  
**Then** el promedio se presenta como 0 y la cantidad de valoraciones como 0  
**And** se informa que todavía no hay votos o comentarios
