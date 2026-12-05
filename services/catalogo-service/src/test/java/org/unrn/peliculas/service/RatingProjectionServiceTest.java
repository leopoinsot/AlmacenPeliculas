package org.unrn.peliculas.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;
import org.unrn.peliculas.model.entity.Actor;
import org.unrn.peliculas.model.entity.Director;
import org.unrn.peliculas.model.entity.Pelicula;
import org.unrn.peliculas.repository.PeliculaRepository;
import org.unrn.peliculas.repository.ProcessedRatingEventRepository;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import({RatingProjectionService.class, RatingProjectionServiceTest.JacksonConfiguration.class})
class RatingProjectionServiceTest {

    @Autowired
    private RatingProjectionService projectionService;
    @Autowired
    private PeliculaRepository peliculaRepository;
    @Autowired
    private ProcessedRatingEventRepository processedRepository;

    @Test
    void calculaPromedioUnaSolaVezPorEventoYPorRating() {
        Pelicula movie = peliculaRepository.saveAndFlush(pelicula());
        Long movieId = movie.toDTO().idPelicula();

        projectionService.procesar(event("event-1", "rating-1", movieId, 5));
        projectionService.procesar(event("event-1", "rating-1", movieId, 5));
        projectionService.procesar(event("event-2", "rating-1", movieId, 5));
        projectionService.procesar(event("event-3", "rating-2", movieId, 3));

        Pelicula refreshed = peliculaRepository.findById(movieId).orElseThrow();
        assertThat(refreshed.cantidadValoraciones()).isEqualTo(2);
        assertThat(refreshed.promedioValoraciones()).isEqualTo(4.0);
        assertThat(processedRepository.findAll()).hasSize(2);
    }

    @Test
    void enviaDatosInvalidosOPeliculaInexistenteComoErrorPermanente() {
        assertThatThrownBy(() -> projectionService.procesar(event("event-1", "rating-1", 999L, 4)))
                .isInstanceOf(PermanentRatingEventException.class);
        assertThatThrownBy(() -> projectionService.procesar(event("event-2", "rating-2", 999L, 9)))
                .isInstanceOf(PermanentRatingEventException.class);
    }

    @Test
    void rechazaEventosMalformedOConVersionYCamposInvalidos() {
        assertThatThrownBy(() -> projectionService.procesar("x".getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                .isInstanceOf(PermanentRatingEventException.class);
        assertThatThrownBy(() -> projectionService.procesar(
                "{\"eventId\":\"e\",\"eventType\":\"invalid\",\"eventVersion\":1}"
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                .isInstanceOf(PermanentRatingEventException.class);
        assertThatThrownBy(() -> projectionService.procesar(
                "{\"eventId\":\"e\",\"eventType\":\"ratings.rating.creado\",\"eventVersion\":2}"
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                .isInstanceOf(PermanentRatingEventException.class);
        assertThatThrownBy(() -> projectionService.procesar(
                "{\"eventId\":\"e\",\"eventType\":\"ratings.rating.creado\",\"eventVersion\":1,\"payload\":[]}"
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                .isInstanceOf(PermanentRatingEventException.class);
        assertThatThrownBy(() -> projectionService.procesar(
                ("{\"eventId\":\"e\",\"eventType\":\"ratings.rating.creado\",\"eventVersion\":1,"
                        + "\"payload\":{\"ratingId\":\"r\",\"peliculaId\":0,\"estrellas\":3}}")
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                .isInstanceOf(PermanentRatingEventException.class);
        assertThatThrownBy(() -> projectionService.procesar(
                ("{\"eventId\":\"e\",\"eventType\":\"ratings.rating.creado\",\"eventVersion\":1,"
                        + "\"payload\":{\"ratingId\":\"r\",\"peliculaId\":42,\"estrellas\":6}}")
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                .isInstanceOf(PermanentRatingEventException.class);
    }

    private byte[] event(String eventId, String ratingId, Long peliculaId, int stars) {
        return ("{\"eventId\":\"" + eventId + "\",\"eventType\":\"ratings.rating.creado\","
                + "\"eventVersion\":1,\"occurredAt\":\"2026-12-02T00:00:00Z\","
                + "\"aggregateId\":\"" + ratingId + "\",\"correlationId\":null,\"causationId\":null,"
                + "\"payload\":{\"ratingId\":\"" + ratingId + "\",\"peliculaId\":" + peliculaId
                + ",\"estrellas\":" + stars + "}}").getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private static Pelicula pelicula() {
        return new Pelicula("Film", LocalDate.of(2020, 1, 1),
                List.of(new Actor("Actor")), List.of(new Director("Director")),
                Formato.DVD, Genero.Accion, "Sinopsis", "Nuevo",
                "small", "large", 10.0, 4);
    }

    @TestConfiguration
    static class JacksonConfiguration {
        @Bean
        ObjectMapper objectMapper() {
            return JsonMapper.builder().build();
        }
    }
}
