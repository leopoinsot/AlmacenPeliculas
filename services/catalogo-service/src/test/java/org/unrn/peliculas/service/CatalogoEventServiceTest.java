package org.unrn.peliculas.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;
import org.unrn.peliculas.model.entity.Actor;
import org.unrn.peliculas.model.entity.CatalogoOutboxEvent;
import org.unrn.peliculas.model.entity.Director;
import org.unrn.peliculas.model.entity.Pelicula;
import org.unrn.peliculas.repository.CatalogoOutboxRepository;
import org.unrn.peliculas.repository.PeliculaRepository;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import({CatalogoEventService.class, CatalogoEventServiceTest.JacksonTestConfiguration.class})
class CatalogoEventServiceTest {

    @Autowired
    private CatalogoEventService eventService;
    @Autowired
    private PeliculaRepository peliculaRepository;
    @Autowired
    private CatalogoOutboxRepository outboxRepository;
    @Autowired
    private ObjectMapper objectMapper;

    @TestConfiguration
    static class JacksonTestConfiguration {
        @Bean
        ObjectMapper objectMapper() {
            return JsonMapper.builder().build();
        }
    }

    @Test
    void creaOutboxYVersionesSeparadasYConservaSecuenciaTrasBajaFisica() {
        Pelicula pelicula = peliculaRepository.saveAndFlush(pelicula(3));
        Long peliculaId = pelicula.toDTO().idPelicula();

        eventService.registrarCreacion(pelicula);
        pelicula.reducirStock(1);
        eventService.registrarStock(pelicula, "AJUSTE_ADMINISTRATIVO");
        eventService.registrarEliminacion(peliculaId);
        eventService.registrarCreacion(pelicula);

        List<CatalogoOutboxEvent> events = outboxRepository.findAll();
        assertThat(events).hasSize(6);
        assertThat(events).extracting(CatalogoOutboxEvent::eventType)
                .containsExactly(
                        CatalogoEventService.PELICULA_CREADA,
                        CatalogoEventService.STOCK_ACTUALIZADO,
                        CatalogoEventService.STOCK_ACTUALIZADO,
                        CatalogoEventService.PELICULA_ELIMINADA,
                        CatalogoEventService.PELICULA_CREADA,
                        CatalogoEventService.STOCK_ACTUALIZADO);
        assertThat(events).extracting(CatalogoOutboxEvent::sequence)
                .containsExactly(1L, 1L, 2L, 2L, 3L, 3L);
        assertThat(events).allSatisfy(event -> {
            var envelope = objectMapper.readTree(event.eventJson());
            assertThat(envelope.path("eventId").asString()).isEqualTo(event.eventId());
            assertThat(envelope.path("eventType").asString()).isEqualTo(event.eventType());
            assertThat(envelope.path("eventVersion").asInt()).isEqualTo(1);
            assertThat(envelope.path("aggregateId").asString()).isEqualTo(peliculaId.toString());
            assertThat(envelope.has("payload")).isTrue();
        });
    }

    @Test
    void registrarActualizacionAvanzaLaVersionYPublicaStockSoloCuandoCambio() {
        Pelicula pelicula = peliculaRepository.saveAndFlush(pelicula(4));
        Long id = pelicula.toDTO().idPelicula();

        eventService.registrarActualizacion(pelicula, false);
        eventService.registrarActualizacion(pelicula, true);

        List<CatalogoOutboxEvent> events = outboxRepository.findAll().stream()
                .filter(event -> event.aggregateId().equals(id.toString())).toList();
        assertThat(events).extracting(CatalogoOutboxEvent::eventType)
                .containsExactly(
                        CatalogoEventService.PELICULA_ACTUALIZADA,
                        CatalogoEventService.PELICULA_ACTUALIZADA,
                        CatalogoEventService.STOCK_ACTUALIZADO);
        assertThat(events).extracting(CatalogoOutboxEvent::sequence).containsExactly(1L, 2L, 1L);
    }

    private static Pelicula pelicula(int stock) {
        return new Pelicula("Matrix", LocalDate.of(1999, 3, 31),
                List.of(new Actor("Keanu Reeves")), List.of(new Director("Lana Wachowski")),
                Formato.DVD, Genero.Accion, "Sinopsis", "Nuevo",
                "chica.jpg", "grande.jpg", 2500.0, stock);
    }
}
