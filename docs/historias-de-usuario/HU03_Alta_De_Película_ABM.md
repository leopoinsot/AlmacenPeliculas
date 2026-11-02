# HU-03: Alta de película (ABM)

**Como:** administrador del sitio web  
**Necesito:** agregar, eliminar y modificar películas del catálogo.  
**Para:** mantener actualizada la información de las películas disponibles.

**Cubre:** RF12  
**Prioridad:** Final  
**SP:** 5

## Criterios de aceptación

- **Dado** que soy un administrador autenticado (Keycloak).
- **Cuando** agrego una nueva película, elimino o modifico una película existente.
- **Entonces** la película debe incorporarse al catálogo, eliminarse del catálogo o actualizarse con la información proporcionada. Los campos obligatorios son título, fecha de salida, precio, formato, género, condición y stock. Se pueden asociar uno o más directores y actores, nuevos o existentes, y cargar una imagen chica e imagen grande.
