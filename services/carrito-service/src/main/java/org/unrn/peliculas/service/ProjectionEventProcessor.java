package org.unrn.peliculas.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.unrn.peliculas.model.entity.Carrito;
import org.unrn.peliculas.model.entity.CatalogoProjection;
import org.unrn.peliculas.model.entity.ProcessedCatalogEvent;
import org.unrn.peliculas.repository.CarritoRepository;
import org.unrn.peliculas.repository.CatalogoProjectionRepository;
import org.unrn.peliculas.repository.ProcessedCatalogEventRepository;

import java.time.Instant;

@Service
public class ProjectionEventProcessor {

    private final ObjectMapper objectMapper;
    private final CatalogoProjectionRepository projectionRepository;
    private final ProcessedCatalogEventRepository processedEventRepository;
    private final CarritoRepository carritoRepository;

    public ProjectionEventProcessor(
            ObjectMapper objectMapper,
            CatalogoProjectionRepository projectionRepository,
            ProcessedCatalogEventRepository processedEventRepository,
            CarritoRepository carritoRepository) {
        this.objectMapper = objectMapper;
        this.projectionRepository = projectionRepository;
        this.processedEventRepository = processedEventRepository;
        this.carritoRepository = carritoRepository;
    }

    @Transactional
    public void procesar(byte[] body) {
        JsonNode event;
        try {
            event = objectMapper.readTree(body);
        } catch (JacksonException exception) {
            throw new PermanentProjectionEventException("El evento no contiene JSON válido.");
        }
        String eventId = textoObligatorio(event, "eventId");
        String eventType = textoObligatorio(event, "eventType");
        if (!eventType.equals(event.path("eventType").asString())) {
            throw new PermanentProjectionEventException("El envelope del evento es inválido.");
        }
        if (event.path("eventVersion").asInt(-1) != 1) {
            throw new PermanentProjectionEventException("Versión de evento no soportada.");
        }
        if (processedEventRepository.existsById(eventId)) {
            return;
        }
        JsonNode payload = event.get("payload");
        if (payload == null || !payload.isObject()) {
            throw new PermanentProjectionEventException("El evento no contiene un payload válido.");
        }
        long peliculaId = enteroObligatorio(payload, "peliculaId");
        CatalogoProjection projection = projectionRepository.findById(peliculaId)
                .orElseGet(() -> new CatalogoProjection(peliculaId));

        switch (eventType) {
            case "catalogo.pelicula.creada", "catalogo.pelicula.actualizada" ->
                    aplicarPelicula(projection, payload);
            case "catalogo.pelicula.eliminada" ->
                    projection.aplicarEliminacion(versionObligatoria(payload, "peliculaVersion"));
            case "catalogo.stock.actualizado" ->
                    projection.aplicarStock(
                            Math.toIntExact(enteroObligatorio(payload, "stockDisponible")),
                            versionObligatoria(payload, "stockVersion"));
            default -> throw new PermanentProjectionEventException(
                    "Tipo de evento no soportado: " + eventType);
        }

        projectionRepository.save(projection);
        for (Carrito carrito : carritoRepository.findAllContainingPelicula(peliculaId)) {
            carrito.aplicarProyeccion(projection);
        }
        processedEventRepository.save(new ProcessedCatalogEvent(eventId, Instant.now()));
    }

    private static void aplicarPelicula(CatalogoProjection projection, JsonNode payload) {
        JsonNode price = payload.get("precioCacheMinor");
        Long priceMinor = price == null || price.isNull() ? null : enteroObligatorio(payload, "precioCacheMinor");
        projection.aplicarPelicula(
                textoOpcional(payload, "titulo"),
                textoOpcional(payload, "imagenChica"),
                payload.path("activo").asBoolean(),
                priceMinor,
                textoOpcional(payload, "moneda"),
                versionObligatoria(payload, "peliculaVersion"));
    }

    private static String textoObligatorio(JsonNode json, String field) {
        JsonNode value = json.get(field);
        if (value == null || !value.isString() || value.asString().isBlank()) {
            throw new PermanentProjectionEventException("Campo requerido inválido: " + field);
        }
        return value.asString();
    }

    private static String textoOpcional(JsonNode json, String field) {
        JsonNode value = json.get(field);
        return value == null || value.isNull() ? null : value.asString();
    }

    private static long enteroObligatorio(JsonNode json, String field) {
        JsonNode value = json.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToLong()) {
            throw new PermanentProjectionEventException("Campo numérico inválido: " + field);
        }
        return value.asLong();
    }

    private static long versionObligatoria(JsonNode json, String field) {
        long version = enteroObligatorio(json, field);
        if (version < 1) {
            throw new PermanentProjectionEventException("Versión inválida: " + field);
        }
        return version;
    }
}
