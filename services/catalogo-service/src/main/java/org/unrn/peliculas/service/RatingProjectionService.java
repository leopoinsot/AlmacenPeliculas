package org.unrn.peliculas.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.unrn.peliculas.model.entity.ProcessedRatingEvent;
import org.unrn.peliculas.model.entity.Pelicula;
import org.unrn.peliculas.repository.PeliculaRepository;
import org.unrn.peliculas.repository.ProcessedRatingEventRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;

@Service
public class RatingProjectionService {

    private final ObjectMapper objectMapper;
    private final PeliculaRepository peliculaRepository;
    private final ProcessedRatingEventRepository processedRepository;

    public RatingProjectionService(
            ObjectMapper objectMapper,
            PeliculaRepository peliculaRepository,
            ProcessedRatingEventRepository processedRepository) {
        this.objectMapper = objectMapper;
        this.peliculaRepository = peliculaRepository;
        this.processedRepository = processedRepository;
    }

    @Transactional
    public void procesar(byte[] body) {
        JsonNode event;
        try {
            event = objectMapper.readTree(body);
        } catch (JacksonException exception) {
            throw new PermanentRatingEventException("El evento no contiene JSON válido.");
        }
        if (!"ratings.rating.creado".equals(texto(event, "eventType"))
                || entero(event, "eventVersion") != 1) {
            throw new PermanentRatingEventException("Tipo o versión de evento no soportados.");
        }
        String eventId = texto(event, "eventId");
        JsonNode payload = event.get("payload");
        if (payload == null || !payload.isObject()) {
            throw new PermanentRatingEventException("El evento no contiene un payload válido.");
        }
        String ratingId = texto(payload, "ratingId");
        long peliculaId = entero(payload, "peliculaId");
        long stars = entero(payload, "estrellas");
        if (peliculaId <= 0 || stars < 1 || stars > 5) {
            throw new PermanentRatingEventException("Los datos del rating están fuera de rango.");
        }
        if (processedRepository.existsById(eventId) || processedRepository.existsByRatingId(ratingId)) {
            return;
        }
        Pelicula pelicula = peliculaRepository.findByIdForRating(peliculaId)
                .orElseThrow(() -> new PermanentRatingEventException(
                        "No existe la película referenciada por el rating."));
        pelicula.registrarValoracion(Math.toIntExact(stars));
        try {
            processedRepository.saveAndFlush(new ProcessedRatingEvent(eventId, ratingId, Instant.now()));
        } catch (DataIntegrityViolationException duplicate) {
            throw new IllegalStateException("Conflicto concurrente al deduplicar el rating " + ratingId, duplicate);
        }
    }

    private static String texto(JsonNode json, String field) {
        JsonNode value = json == null ? null : json.get(field);
        if (value == null || !value.isString() || value.asString().isBlank()) {
            throw new PermanentRatingEventException("Campo requerido inválido: " + field);
        }
        return value.asString();
    }

    private static long entero(JsonNode json, String field) {
        JsonNode value = json == null ? null : json.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToLong()) {
            throw new PermanentRatingEventException("Campo numérico inválido: " + field);
        }
        return value.asLong();
    }
}
