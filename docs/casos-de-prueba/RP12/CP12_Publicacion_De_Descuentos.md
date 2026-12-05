# CP12: Publicación de descuentos

## Caso 12.1: Consultar promociones elegibles

**Precondiciones**
- La hora de prueba está dentro del intervalo de un descuento publicado para película `1`.
- Existe además un descuento no publicado, uno con inicio futuro, uno vencido y uno vigente para película `2`.

**Datos de entrada**
- `GET /descuentos/vigentes?peliculaIds=1`

**Pasos**
1. Consultar descuentos vigentes para película `1`.
2. Consultar descuentos para película `2`.
3. Comparar resultado con el estado y período configurados.

**Resultado esperado**
- Ambas consultas responden `200 OK`.
- Para película `1` se incluye únicamente la promoción publicada y dentro del período.
- La respuesta contiene película, monto y fechas; las promociones de película `2` no se mezclan en la primera respuesta.

## Caso 12.2: Verificar límites inclusivos del período

**Precondiciones**
- El reloj de prueba puede fijarse a `2026-12-10T12:00:00`.
- Descuento publicado con `fechaInicio` y `fechaFin` iguales a ese instante.

**Datos de entrada**
- `GET /descuentos/vigentes?peliculaIds=1`.

**Pasos**
1. Ejecutar la consulta exactamente en el inicio/fin configurados.

**Resultado esperado**
- El descuento se incluye en el resultado, dado que ambos extremos son inclusivos.

## Caso 12.3: Rechazar parámetros inválidos

**Precondiciones**
- El servicio está disponible.

**Datos de entrada**
- Consultas sin `peliculaIds`, con ID `0`, con ID negativo y con más de 100 IDs.

**Pasos**
1. Ejecutar cada consulta inválida.

**Resultado esperado**
- Cada consulta responde `400 Bad Request`.
- No se devuelven descuentos ni se ejecuta una consulta con parámetros inválidos.
