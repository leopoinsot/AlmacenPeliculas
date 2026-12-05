# HU-15: Votar y comentar una película

**Como:** cliente autenticado  
**Necesito:** calificar una película de 1 a 5 estrellas y dejar un comentario.  
**Para:** compartir mi opinión con otros clientes y contribuir al promedio visible.

**Cubre:** RF-11  
**Prioridad:** Final

## Criterios de aceptación

### Escenario: registrar una valoración válida

**Given** que el cliente autenticado todavía no votó la película  
**When** envía una valoración entre 1 y 5 estrellas junto con un comentario  
**Then** la valoración queda registrada y se responde `201 Created`  
**And** el voto aparece en el listado de valoraciones de la película  
**And** el promedio y la cantidad de valoraciones se actualizan

### Escenario: rechazar una segunda valoración del mismo cliente

**Given** que el cliente ya votó la película  
**When** intenta registrar otro voto para esa misma película  
**Then** se responde `409 Conflict`  
**And** se conserva sin cambios la valoración original

### Escenario: rechazar una cantidad de estrellas fuera del rango

**Given** que el cliente autenticado todavía no votó la película  
**When** envía menos de 1 o más de 5 estrellas  
**Then** se rechaza la solicitud como inválida y no se registra una valoración
