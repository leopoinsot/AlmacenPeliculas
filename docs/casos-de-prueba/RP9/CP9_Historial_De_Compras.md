# CP9: Historial de compras

## Caso 9.1: Consultar el historial propio ordenado

**Precondiciones**
- Cliente A tiene dos compras confirmadas, una más reciente que la otra, con productos y totales conocidos.
- Cliente B tiene una compra confirmada.
- El token A y el token B tienen distintos claims `sub`.

**Datos de entrada**
- `GET /compras` con el token de A.

**Pasos**
1. Autenticarse como A y consultar el historial.
2. Revisar fecha, productos, cantidades e importes de cada elemento.
3. Repetir con el token de B.

**Resultado esperado**
- Cada solicitud responde `200 OK`.
- A recibe solo sus dos compras confirmadas en orden descendente por fecha; B recibe solo su compra.
- Los datos históricos coinciden con cada transacción, sin depender de datos actuales de catálogo.

## Caso 9.2: Historial vacío

**Precondiciones**
- El cliente autenticado no tiene compras confirmadas.

**Datos de entrada**
- `GET /compras` con el token del cliente.

**Pasos**
1. Consultar el historial.

**Resultado esperado**
- La API responde `200 OK` con `[]`.

## Caso 9.3: Solicitud sin autenticación

**Precondiciones**
- No se envía token o se envía uno inválido.

**Datos de entrada**
- `GET /compras` sin `Authorization: Bearer`.

**Pasos**
1. Consultar el historial sin credenciales válidas.

**Resultado esperado**
- La API responde `401 Unauthorized` y no revela datos de compras.
