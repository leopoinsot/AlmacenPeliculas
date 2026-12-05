# RP9: Historial de compras

**Historia de usuario:** HU-14: Consultar historial de compras

## Descripción

Validar que el cliente autenticado consulte únicamente sus compras confirmadas, con sus datos históricos y orden cronológico descendente, y que un historial vacío se represente con una lista vacía.

## Alcance y datos

- API: `GET /compras` (servicio Compras; en el entorno integrado se accede mediante el gateway).
- Autenticación: JWT válido; la identidad se obtiene del claim `sub`, nunca de un ID enviado por el cliente.
- Preparar dos clientes con al menos dos compras confirmadas cada uno y, si el modelo de prueba lo permite, una compra pendiente o fallida.

## Criterios de aceptación de prueba

- Solo se devuelven compras confirmadas pertenecientes al `sub` autenticado.
- Cada elemento conserva fecha, productos, cantidades y montos de la compra confirmada.
- El orden es de fecha más reciente a más antigua.
- Sin compras confirmadas se responde `200 OK` con `[]`; sin token válido se responde `401 Unauthorized`.
