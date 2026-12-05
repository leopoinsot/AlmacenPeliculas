package org.unrn.peliculas.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;
import org.unrn.peliculas.model.dto.RatingRequest;
import org.unrn.peliculas.repository.RatingOutboxRepository;
import org.unrn.peliculas.repository.RatingRepository;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import({RatingService.class, RatingServiceTest.JacksonConfiguration.class})
class RatingServiceTest {

    @Autowired
    private RatingService ratingService;
    @Autowired
    private RatingRepository ratingRepository;
    @Autowired
    private RatingOutboxRepository outboxRepository;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void persisteRatingInmutableYOutboxSinComentarioNiDatosPersonales() throws Exception {
        var saved = ratingService.crear(42L, new RatingRequest(5, "Comentario privado"),
                jwt("subject-1"));

        assertThat(saved.ratingId()).isNotNull();
        assertThat(ratingRepository.findAllByPeliculaIdOrderByCreatedAtDesc(42L)).hasSize(1);
        assertThat(outboxRepository.findAll()).hasSize(1);
        var event = objectMapper.readTree(outboxRepository.findAll().getFirst().eventJson());
        assertThat(event.path("eventType").asString()).isEqualTo("ratings.rating.creado");
        assertThat(event.path("payload").path("ratingId").asString()).isEqualTo(saved.ratingId().toString());
        assertThat(event.path("payload").path("estrellas").asInt()).isEqualTo(5);
        assertThat(event.path("payload").path("comentario").isMissingNode()).isTrue();
        assertThat(event.path("payload").path("sub").isMissingNode()).isTrue();
        assertThat(outboxRepository.findAll().getFirst().eventJson()).doesNotContain("Comentario privado");
    }

    @Test
    void impideVotoDuplicadoPorUsuarioYPelicula() {
        ratingService.crear(42L, new RatingRequest(4, null), jwt("subject-1"));

        assertThatThrownBy(() -> ratingService.crear(42L, new RatingRequest(2, null), jwt("subject-1")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("ya calificó");
        assertThat(ratingRepository.findAll()).hasSize(1);
        assertThat(outboxRepository.findAll()).hasSize(1);
    }

    @Test
    void rechazaEstrellasInvalidasYConsultaSoloPeliculasValidas() {
        assertThatThrownBy(() -> ratingService.crear(42L, new RatingRequest(0, null), jwt("subject-1")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ratingService.porPelicula(0L))
                .isInstanceOf(ResponseStatusException.class);
        assertThat(ratingRepository.findAll()).isEmpty();
    }

    @Test
    void rechazaJwtSinSubjectYRequestNulo() {
        Jwt noSubject = Jwt.withTokenValue("token").header("alg", "none").claim("email", "user@example.test").build();
        assertThatThrownBy(() -> ratingService.crear(42L, new RatingRequest(4, null), noSubject))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("no contiene sub");
        assertThatThrownBy(() -> ratingService.crear(42L, null, jwt("subject-1")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("obligatorio");
    }

    @Test
    void listarRatingDeUnaPeliculaValidaDevuelveLosRatingsPersistidos() {
        var saved = ratingService.crear(42L, new RatingRequest(4, null), jwt("subject-1"));

        assertThat(ratingService.porPelicula(42L)).containsExactly(saved);
    }

    private static Jwt jwt(String subject) {
        return Jwt.withTokenValue("token").header("alg", "none").subject(subject).build();
    }

    @TestConfiguration
    static class JacksonConfiguration {
        @Bean
        ObjectMapper objectMapper() {
            return JsonMapper.builder().build();
        }
    }
}
