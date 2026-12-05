# HU-14: Consultar historial de compras

**Como:** cliente autenticado  
**Necesito:** consultar mis compras anteriores.  
**Para:** revisar las fechas, los productos y los importes de cada transacción.

**Cubre:** RF-9  
**Prioridad:** Final

## Criterios de aceptación

### Escenario: consultar compras propias

**Given** que el cliente autenticado tiene compras confirmadas  
**When** consulta su historial de compras  
**Then** se muestran sus compras con fecha, productos, cantidades e importes  
**And** se ordenan desde la más reciente a la más antigua  
**And** no se exponen compras de otros clientes

### Escenario: cliente sin compras confirmadas

**Given** que el cliente autenticado todavía no tiene compras confirmadas  
**When** consulta su historial  
**Then** recibe una lista vacía y no un error

### Escenario: acceso sin autenticación

**Given** que la solicitud no presenta un token válido  
**When** intenta consultar el historial  
**Then** el acceso se rechaza con `401 Unauthorized`
