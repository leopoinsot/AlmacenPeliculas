package org.unrn.peliculas.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.unrn.peliculas.model.dto.RatingDTO;
import org.unrn.peliculas.model.dto.RatingRequest;
import org.unrn.peliculas.model.entity.Rating;
import org.unrn.peliculas.model.entity.RatingOutboxEvent;
import org.unrn.peliculas.model.event.RatingCreatedPayload;
import org.unrn.peliculas.model.event.RatingEventEnvelope;
import org.unrn.peliculas.repository.RatingOutboxRepository;
import org.unrn.peliculas.repository.RatingRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class RatingService {

    public static final String EVENT_TYPE = "ratings.rating.creado";

    private final RatingRepository ratingRepository;
    private final RatingOutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

    public RatingService(
            RatingRepository ratingRepository,
            RatingOutboxRepository outboxRepository,
            ObjectMapper objectMapper) {
        this.ratingRepository = ratingRepository;
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public RatingDTO crear(Long peliculaId, RatingRequest request, Jwt jwt) {
        String keycloakSubject = jwt.getSubject();
        if (keycloakSubject == null || keycloakSubject.isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El token no contiene sub.");
        }
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El voto es obligatorio.");
        }
        if (ratingRepository.existsByKeycloakSubjectAndPeliculaId(keycloakSubject, peliculaId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El usuario ya calificó esta película; los ratings son inmutables.");
        }

        Instant now = Instant.now();
        Rating rating = new Rating(keycloakSubject, peliculaId, request.estrellas(), request.comentario(), now);
        try {
            rating = ratingRepository.saveAndFlush(rating);
        } catch (DataIntegrityViolationException duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El usuario ya calificó esta película; los ratings son inmutables.", duplicate);
        }

        String eventId = UUID.randomUUID().toString();
        RatingCreatedPayload payload = new RatingCreatedPayload(
                rating.id().toString(), rating.peliculaId(), rating.estrellas());
        RatingEventEnvelope<RatingCreatedPayload> envelope = new RatingEventEnvelope<>(
                eventId, EVENT_TYPE, 1, now, rating.id().toString(), null, null, payload);
        try {
            outboxRepository.save(new RatingOutboxEvent(
                    eventId, EVENT_TYPE, rating.id().toString(),
                    objectMapper.writeValueAsString(envelope), now));
        } catch (JacksonException exception) {
            throw new IllegalStateException("No se pudo serializar el evento de rating.", exception);
        }
        return RatingDTO.from(rating);
    }

    @Transactional(readOnly = true)
    public List<RatingDTO> porPelicula(Long peliculaId) {
        if (peliculaId == null || peliculaId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El id de película debe ser positivo.");
        }
        return ratingRepository.findAllByPeliculaIdOrderByCreatedAtDesc(peliculaId)
                .stream().map(RatingDTO::from).toList();
    }
}
