package org.unrn.peliculas.service;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.unrn.peliculas.model.dto.RatingRequest;
import org.unrn.peliculas.repository.RatingOutboxRepository;
import org.unrn.peliculas.repository.RatingRepository;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RatingServiceFailureTest {

    @Test
    void transformaUnaColisionDePersistenciaEnConflictoDeVotoDuplicado() {
        RatingRepository ratings = mock(RatingRepository.class);
        RatingOutboxRepository outbox = mock(RatingOutboxRepository.class);
        when(ratings.existsByKeycloakSubjectAndPeliculaId("subject-1", 42L)).thenReturn(false);
        when(ratings.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate"));
        RatingService service = new RatingService(ratings, outbox, JsonMapper.builder().build());
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject("subject-1").build();

        assertThatThrownBy(() -> service.crear(42L, new RatingRequest(5, null), jwt))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class)
                .hasMessageContaining("ya calificó");
        verifyNoInteractions(outbox);
    }

    @Test
    void transformaFalloDeSerializacionEnErrorDeAplicacion() throws Exception {
        RatingRepository ratings = mock(RatingRepository.class);
        RatingOutboxRepository outbox = mock(RatingOutboxRepository.class);
        ObjectMapper mapper = mock(ObjectMapper.class);
        when(ratings.existsByKeycloakSubjectAndPeliculaId("subject-1", 42L)).thenReturn(false);
        org.unrn.peliculas.model.entity.Rating rating =
                new org.unrn.peliculas.model.entity.Rating("subject-1", 42L, 5, null, java.time.Instant.now());
        var id = org.unrn.peliculas.model.entity.Rating.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(rating, 1L);
        when(ratings.saveAndFlush(any())).thenReturn(rating);
        when(mapper.writeValueAsString(any())).thenThrow(new tools.jackson.core.JacksonException("serialization") {});
        RatingService service = new RatingService(ratings, outbox, mapper);
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject("subject-1").build();

        assertThatThrownBy(() -> service.crear(42L, new RatingRequest(5, null), jwt))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("serializar");
    }
}
