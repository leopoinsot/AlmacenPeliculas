# RP11: Gestión de descuentos

**Historia de usuario:** HU-16: Administrar descuentos

## Descripción

Probar la creación, modificación y eliminación de descuentos con película asociada, fechas de vigencia, monto fijo positivo y estado de publicación; validar rechazos de datos inválidos y control de autorización.

## Alcance y datos

- API de administración: `GET /descuentos`, `POST /descuentos`, `PUT /descuentos/{id}` y `DELETE /descuentos/{id}`.
- Solicitud de referencia: `{"peliculaId":1,"fechaInicio":"2026-12-01T00:00:00","fechaFin":"2026-12-31T23:59:59","montoADescontar":100.00,"publicado":true}`.
- Ejecutar operaciones con una identidad autorizada como administrador y otra sin dicho permiso.

## Criterios de aceptación de prueba

- La creación responde `201 Created`; modificación `200 OK`; eliminación `204 No Content`.
- El período acepta inicio igual a fin; rechaza fecha fin anterior al inicio.
- El monto debe ser positivo y admitir como máximo dos decimales; los datos inválidos responden `400 Bad Request`.
- El descuento eliminado deja de aparecer en consultas y una identidad no autorizada no puede modificar datos.
