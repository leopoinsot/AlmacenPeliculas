# CP11: Gestión de descuentos

## Caso 11.1: Crear un descuento publicado

**Precondiciones**
- Existe la película `1`.
- El administrador tiene una identidad autorizada.

**Datos de entrada**
- `{"peliculaId":1,"fechaInicio":"2026-12-01T00:00:00","fechaFin":"2026-12-31T23:59:59","montoADescontar":100.00,"publicado":true}`

**Pasos**
1. Enviar `POST /descuentos` con el cuerpo indicado y el token administrativo.
2. Consultar `GET /descuentos`.

**Resultado esperado**
- POST responde `201 Created` con el identificador generado y los datos recibidos.
- GET incluye el descuento creado.

## Caso 11.2: Modificar y eliminar un descuento

**Precondiciones**
- Existe el descuento `7` creado por el Caso 11.1.

**Datos de entrada**
- Modificación: actualizar el monto a `125.50` y `publicado` a `false`, conservando un período válido.

**Pasos**
1. Enviar `PUT /descuentos/7`.
2. Verificar los datos modificados mediante `GET /descuentos`.
3. Enviar `DELETE /descuentos/7`.
4. Consultar de nuevo el listado.

**Resultado esperado**
- PUT responde `200 OK` con monto `125.50` y `publicado=false`.
- DELETE responde `204 No Content`; el descuento ya no aparece.

## Caso 11.3: Rechazar monto y período inválidos

**Precondiciones**
- El administrador está autorizado.

**Datos de entrada**
- Probar monto `0`, monto `-1`, monto `10.999` y fecha fin anterior a fecha inicio.

**Pasos**
1. Enviar cada combinación a `POST /descuentos`.

**Resultado esperado**
- Cada solicitud responde `400 Bad Request`.
- No se crea ningún descuento con esos datos.

## Caso 11.4: Proteger administración frente a usuario no autorizado

**Precondiciones**
- Se dispone de un token válido de cliente sin permiso administrativo.

**Datos de entrada**
- Intentar `POST /descuentos` con el cuerpo válido del Caso 11.1.

**Pasos**
1. Enviar la solicitud con el token del cliente.

**Resultado esperado**
- La operación se rechaza con `403 Forbidden` (o `401 Unauthorized` si el token no es válido).
- El listado de descuentos no cambia.
