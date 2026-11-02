# HU-13: Confirmar compra

**Como:** cliente autenticado  
**Quiero:** confirmar la compra desde el carrito.  
**Para:** adquirir las películas seleccionadas.

**Cubre:** RF7  
**Prioridad:** Cursar  
**SP:** 8

## Criterios de aceptación

- Se valida el stock disponible de cada ítem antes de confirmar.
- Si algún producto no tiene stock suficiente, la compra se rechaza y se le avisa al usuario.
- Al confirmar, se genera el registro de compra.
- Se descuentan las unidades compradas del stock general de cada película.
- Al completarse con éxito, el carrito del cliente queda vacío.
- Se calcula el monto total a pagar, sumando los subtotales de cada ítem y aplicando los descuentos vigentes si los hubiera.
