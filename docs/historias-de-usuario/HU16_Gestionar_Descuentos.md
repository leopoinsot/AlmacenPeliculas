# HU-16: Administrar descuentos

**Como:** administrador  
**Necesito:** crear, modificar y eliminar descuentos con un período de vigencia y un monto a descontar.  
**Para:** gestionar las promociones que se publicarán en el sitio.

**Cubre:** RF-13  
**Prioridad:** Final

## Criterios de aceptación

### Escenario: crear un descuento válido

**Given** que el administrador cuenta con acceso autorizado  
**When** registra una película, fecha de inicio, fecha de fin, monto positivo y estado de publicación  
**Then** el descuento se guarda y la API responde `201 Created` con sus datos

### Escenario: modificar o eliminar un descuento

**Given** que existe un descuento administrado por el sistema  
**When** el administrador lo modifica con datos válidos o solicita eliminarlo  
**Then** se actualizan los datos o se elimina el descuento  
**And** la API responde `200 OK` al modificar o `204 No Content` al eliminar

### Escenario: rechazar fechas o monto inválidos

**Given** que el administrador envía un período invertido o un monto nulo, cero o negativo  
**When** intenta guardar el descuento  
**Then** se responde `400 Bad Request` y no se guarda un descuento inválido

### Escenario: impedir la administración no autorizada

**Given** que el usuario no tiene permisos de administrador  
**When** intenta crear, modificar o eliminar un descuento  
**Then** se rechaza la operación sin alterar los descuentos
