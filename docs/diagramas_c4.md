## Diagrama de Contexto (C4 Nivel 1)

```mermaid
C4Context
    title Diagrama de Contexto
    Person(cliente, "Cliente", "Busca, compra y califica películas")
    Person(admin, "Administrador", "Mantiene actualizado el catálogo y las promociones")

    Boundary(b1, "API") {
        System(sistema, "Almacén de Películas", "Permite listar y comprar películas, gestionar carrito, ratings, descuentos y notificar compras")
    }
    Boundary(b2, "Servicios Externos") {
        System_Ext(keycloak, "Keycloak", "Identity Provider: autenticación y autorización (SSO / OIDC)")
        System_Ext(email, "Proveedor de Email (SMTP)", "Envía el email con el detalle de cada compra")
        System_Ext(whatsapp, "WhatsApp Business API", "(Futuro) Envío de notificaciones de compra por WhatsApp")
    }
    Rel(cliente, sistema, "Navega catálogo, compra y vota películas", "HTTPS")
    Rel(admin, sistema, "Administra catálogo y descuentos", "HTTPS")
    Rel(sistema, keycloak, "Delega login y valida tokens", "OIDC / HTTPS")
    Rel(sistema, email, "Envía comprobante de compra", "SMTP")
    Rel(sistema, whatsapp, "(Futuro) Envía comprobante de compra", "API HTTPS")
    UpdateLayoutConfig($c4ShapeInRow="3", $c4BoundaryInRow="2")
```

## Diagrama de Contenedores (C4 Nivel 2)

```mermaid
C4Container
    title Diagrama de Contenedores
    Person(cliente, "Cliente", "Compra y califica películas")
    Person(admin, "Administrador", "Gestiona catálogo y descuentos")

    System_Boundary(sistema, "El Almacén de Películas Online") {
        Container(frontend, "Front-end Web", "React (SPA monolítica)", "Home, detalle de película, carrito, historial de compras, panel de administración")
        Container(catalogo, "Catálogo Service", "Spring Boot / JPA", "ABM de películas, búsqueda, listado, detalle, stock")
        Container(usuarios, "Usuarios Service", "Spring Boot / JPA", "Datos de perfil de cliente/administrador (roles gestionados en Keycloak)")
        Container(carrito, "Carrito Service", "Spring Boot / JPA", "Alta/baja de ítems, cálculo de total del carrito")
        Container(compras, "Compras Service", "Spring Boot", "Confirma compras, aplica descuentos, controla stock, registra historial")
        Container(ratings, "Ratings Service", "Spring Boot / JPA", "Votos y comentarios de clientes, cálculo de promedio")
        Container(descuentos, "Descuentos Service", "Spring Boot / JPA", "ABM de descuentos y vigencia por rango de fechas")
        Container(notificaciones, "Notificaciones Service", "Spring Boot", "Consume eventos de compra y envía email (a futuro WhatsApp)")
        ContainerDb(dbCatalogo, "BD Catálogo", "H2 (relacional)", "Película, Actor, Director y tablas intermedias")
        ContainerDb(dbUsuarios, "BD Usuarios", "H2 (relacional)", "Usuario, Sesión/Token")
        ContainerDb(dbCarrito, "BD Carrito", "H2 (relacional)", "Carrito, CarritoItem")
        ContainerDb(dbCompras, "BD Compras", "MongoDB (NoSQL documental)", "Compra, CompraItem")
        ContainerDb(dbRatings, "BD Ratings", "H2 (relacional)", "Rating")
        ContainerDb(dbDescuentos, "BD Descuentos", "H2 (relacional)", "Descuento")
        Container(broker, "Message Broker", "RabbitMQ", "Comunicación asíncrona entre microservicios (eventos de dominio)")
    }

    System_Ext(keycloak, "Keycloak", "Identity Provider (OIDC)")
    System_Ext(email, "Servidor de Email (SMTP)", "Envío de correos")
    Rel(cliente, frontend, "Usa", "HTTPS")
    Rel(admin, frontend, "Usa", "HTTPS")
    Rel(frontend, keycloak, "Login / Logout", "OIDC")
    Rel(frontend, catalogo, "Lista, busca y muestra detalle de películas / ABM", "HTTPS/JSON")
    Rel(frontend, carrito, "Agrega, quita y consulta carrito", "HTTPS/JSON")
    Rel(frontend, compras, "Confirma compra / consulta historial", "HTTPS/JSON")
    Rel(frontend, ratings, "Vota y consulta ratings", "HTTPS/JSON")
    Rel(frontend, descuentos, "Consulta descuentos vigentes / ABM", "HTTPS/JSON")
    Rel(catalogo, dbCatalogo, "Lee/Escribe", "JDBC")
    Rel(usuarios, dbUsuarios, "Lee/Escribe", "JDBC")
    Rel(carrito, dbCarrito, "Lee/Escribe", "JDBC")
    Rel(compras, dbCompras, "Lee/Escribe", "Driver NoSQL")
    Rel(ratings, dbRatings, "Lee/Escribe", "JDBC")
    Rel(descuentos, dbDescuentos, "Lee/Escribe", "JDBC")
    Rel(carrito, catalogo, "Valida stock y precio", "HTTPS/JSON")
    Rel(compras, catalogo, "Descuenta stock", "HTTPS/JSON")
    Rel(compras, carrito, "Obtiene ítems a confirmar", "HTTPS/JSON")
    Rel(compras, descuentos, "Consulta descuento vigente", "HTTPS/JSON")
    Rel(ratings, catalogo, "Referencia película calificada", "HTTPS/JSON")
    Rel(compras, broker, "Publica evento CompraRealizada", "AMQP")
    Rel(notificaciones, broker, "Consume evento CompraRealizada", "AMQP")
    Rel(notificaciones, email, "Envía comprobante de compra", "SMTP")
    Rel(catalogo, keycloak, "Valida JWT (rol admin p/ ABM)", "OIDC")
    Rel(carrito, keycloak, "Valida JWT (rol cliente)", "OIDC")
    Rel(compras, keycloak, "Valida JWT (rol cliente)", "OIDC")
    Rel(ratings, keycloak, "Valida JWT (rol cliente)", "OIDC")
    Rel(descuentos, keycloak, "Valida JWT (rol admin)", "OIDC")
    UpdateLayoutConfig($c4ShapeInRow="4", $c4BoundaryInRow="1")
```

## Diagrama de Componentes - Compras (C4 Nivel 3)

```mermaid
C4Component
    title Diagrama de Componentes — Compras Service (C4 Nivel 3)
    Container(frontend, "Front-end Web", "React (SPA)", "Carrito, confirmación de compra, historial")
    Container(carrito, "Carrito Service", "Spring Boot", "Gestiona el carrito de compras")
    Container(catalogo, "Catálogo Service", "Spring Boot", "Catálogo de películas y stock")
    Container(descuentos, "Descuentos Service", "Spring Boot", "Descuentos vigentes")
    ContainerDb(dbCompras, "BD Compras", "MongoDB (NoSQL documental)", "Compra, CompraItem")
    Container(broker, "RabbitMQ", "Message Broker", "Exchange almacen.eventos")
    System_Ext(keycloak, "Keycloak", "Identity Provider (OIDC)")

    Container_Boundary(compras, "Compras Service") {
        Component(controller, "ComprasController", "Spring REST Controller", "Expone POST /compras (confirmar compra) y GET /compras/{clienteId} (historial)")
        Component(security, "SecurityFilter", "Spring Security (Resource Server)", "Valida el JWT del request y extrae clienteId/rol antes de llegar al controller")
        Component(orquestador, "CompraOrchestrator", "Spring Service (Application Layer)", "Coordina el caso de uso 'confirmar compra': obtiene carrito, valida stock, aplica descuento, persiste y publica el evento")
        Component(carritoClient, "CarritoClient", "REST Client (Feign/RestTemplate)", "Obtiene los ítems vigentes del carrito del cliente")
        Component(catalogoClient, "CatalogoClient", "REST Client (Feign/RestTemplate)", "Valida stock disponible y lo descuenta de forma síncrona (control de concurrencia, RF15)")
        Component(descuentosClient, "DescuentosClient", "REST Client (Feign/RestTemplate)", "Consulta si existe un descuento vigente para la fecha de la compra")
        Component(compraFactory, "Compra (Agregado de Dominio)", "Clase de dominio Java", "Construye y valida el objeto Compra: ítems, descuentoAplicado y total calculado")
        Component(compraRepo, "CompraRepository", "Spring Data MongoDB", "Persiste y consulta compras (registro e historial, RF8/RF9)")
        Component(eventPublisher, "CompraEventPublisher", "Spring AMQP (RabbitTemplate)", "Arma y publica el evento compra.realizada luego de persistir la compra")
        Component(exceptionHandler, "GlobalExceptionHandler", "Spring @ControllerAdvice", "Traduce errores de negocio (sin stock, carrito vacío, etc.) a respuestas HTTP claras")
    }

    Rel(frontend, controller, "POST /compras, GET /compras/{clienteId}", "HTTPS/JSON")
    Rel(controller, security, "Pasa por filtro de seguridad")
    Rel(security, keycloak, "Valida token", "OIDC/JWT")
    Rel(controller, orquestador, "Delega el caso de uso")
    Rel(controller, exceptionHandler, "Errores de negocio / validación")
    Rel(orquestador, carritoClient, "1. Obtiene ítems del carrito")
    Rel(carritoClient, carrito, "GET /carritos/{clienteId}", "HTTPS/JSON")
    Rel(orquestador, catalogoClient, "2. Valida y descuenta stock (síncrono)")
    Rel(catalogoClient, catalogo, "PATCH /peliculas/{id}/stock", "HTTPS/JSON")
    Rel(orquestador, descuentosClient, "3. Consulta descuento vigente (síncrono)")
    Rel(descuentosClient, descuentos, "GET /descuentos/vigente?fecha=", "HTTPS/JSON")
    Rel(orquestador, compraFactory, "4. Construye el agregado Compra con total final")
    Rel(orquestador, compraRepo, "5. Persiste la compra")
    Rel(compraRepo, dbCompras, "Lee/Escribe", "Driver Mongo")
    Rel(orquestador, eventPublisher, "6. Solicita publicar el evento")
    Rel(eventPublisher, broker, "Publica compra.realizada", "AMQP")
    UpdateLayoutConfig($c4ShapeInRow="3", $c4BoundaryInRow="1")
```

## Diagrama de Componentes - Catálogo (C4 Nivel 3)

```mermaid
C4Component
    title Diagrama de Componentes — Catálogo Service (C4 Nivel 3)
    Container(frontend, "Front-end Web", "React (SPA)", "Home, detalle, búsqueda, ABM (admin)")
    Container(carrito, "Carrito Service", "Spring Boot", "Consulta stock/precio al agregar ítems")
    Container(compras, "Compras Service", "Spring Boot", "Valida y descuenta stock al confirmar compra")
    ContainerDb(dbCatalogo, "BD Catálogo", "H2 (relacional)", "Película, Actor, Director y tablas intermedias")
    Container(broker, "RabbitMQ", "Message Broker", "Exchange almacen.eventos")
    System_Ext(keycloak, "Keycloak", "Identity Provider (OIDC)")

    Container_Boundary(catalogo, "Catálogo Service") {
        Component(peliculaController, "PeliculaController", "Spring REST Controller", "Expone GET /peliculas (listado), GET /peliculas/{id} (detalle), GET /peliculas/buscar, POST y PUT /peliculas (ABM)")
        Component(stockController, "StockController", "Spring REST Controller", "Expone PATCH /peliculas/{id}/stock, usado de forma síncrona por carrito-service y compras-service")
        Component(security, "SecurityFilter", "Spring Security (Resource Server)", "Valida el JWT; exige rol ADMINISTRADOR para POST/PUT de películas")
        Component(peliculaService, "PeliculaService", "Spring Service (Application Layer)", "Orquesta el ABM, el listado ordenado (RF1) y el armado del detalle (RF2)")
        Component(stockManager, "StockManager", "Spring Service + @Version (JPA)", "Aplica control de concurrencia optimista sobre el stock al validar/descontar (RF15)")
        Component(peliculaRepo, "PeliculaRepository", "Spring Data JPA", "CRUD de Película")
        Component(actorRepo, "ActorRepository", "Spring Data JPA", "CRUD de Actor y relación Película-Actor")
        Component(directorRepo, "DirectorRepository", "Spring Data JPA", "CRUD de Director y relación Película-Director")
        Component(ratingListener, "RatingPromedioListener", "Spring AMQP (@RabbitListener)", "Consume el evento rating.creado y actualiza el promedio de estrellas denormalizado en Película")
        Component(peliculaEventPublisher, "PeliculaEventPublisher", "Spring AMQP (RabbitTemplate)", "Publica el evento pelicula.actualizada cuando el admin modifica precio, stock u otros datos")
        Component(exceptionHandler, "GlobalExceptionHandler", "Spring @ControllerAdvice", "Traduce errores de negocio (sin stock, película inexistente, conflicto de concurrencia) a respuestas HTTP claras")
    }

    Rel(frontend, peliculaController, "GET /peliculas, GET /peliculas/{id}, GET /peliculas/buscar, POST/PUT /peliculas", "HTTPS/JSON")
    Rel(carrito, stockController, "GET /peliculas/{id}/stock (validar)", "HTTPS/JSON")
    Rel(compras, stockController, "PATCH /peliculas/{id}/stock (descontar)", "HTTPS/JSON")
    Rel(peliculaController, security, "Pasa por filtro de seguridad")
    Rel(stockController, security, "Pasa por filtro de seguridad")
    Rel(security, keycloak, "Valida token", "OIDC/JWT")
    Rel(peliculaController, peliculaService, "Delega ABM / listado / detalle")
    Rel(peliculaController, exceptionHandler, "Errores de negocio / validación")
    Rel(peliculaService, peliculaRepo, "Lee/Escribe Película")
    Rel(peliculaService, actorRepo, "Lee/Escribe Actor")
    Rel(peliculaService, directorRepo, "Lee/Escribe Director")
    Rel(peliculaService, peliculaEventPublisher, "Notifica cambios (precio/stock/datos)")
    Rel(stockController, stockManager, "Delega validación/descuento de stock")
    Rel(stockManager, peliculaRepo, "Lee/Actualiza stock (con control de versión)")
    Rel(stockManager, exceptionHandler, "Conflicto de concurrencia / sin stock")
    Rel(peliculaRepo, dbCatalogo, "Lee/Escribe", "JDBC")
    Rel(actorRepo, dbCatalogo, "Lee/Escribe", "JDBC")
    Rel(directorRepo, dbCatalogo, "Lee/Escribe", "JDBC")
    Rel(peliculaEventPublisher, broker, "Publica pelicula.actualizada", "AMQP")
    Rel(broker, ratingListener, "Entrega evento rating.creado", "AMQP")
    Rel(ratingListener, peliculaService, "Solicita actualizar promedio")
    UpdateLayoutConfig($c4ShapeInRow="3", $c4BoundaryInRow="1")
```
