# HU-17: Publicar descuentos en el sitio web

**Como:** cliente del sitio web  
**Necesito:** consultar las promociones publicadas que están dentro de su período de vigencia.  
**Para:** conocer los descuentos disponibles antes de comprar.

**Cubre:** RF-14  
**Prioridad:** Final

## Criterios de aceptación

### Escenario: mostrar descuentos publicados y vigentes

**Given** que hay descuentos publicados dentro de su rango de fechas para las películas consultadas  
**When** el sitio solicita las promociones vigentes  
**Then** se muestran el identificador de película, el monto a descontar y las fechas de vigencia

### Escenario: no mostrar descuentos no publicados o fuera de vigencia

**Given** que un descuento está sin publicar o la fecha actual está fuera de su período  
**When** el sitio consulta descuentos vigentes  
**Then** ese descuento no se incluye en la respuesta

### Escenario: consulta sin identificadores válidos

**Given** que la solicitud no incluye identificadores de película positivos  
**When** se consultan los descuentos vigentes  
**Then** la API responde `400 Bad Request`
