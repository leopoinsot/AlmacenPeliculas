package org.unrn.peliculas.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;
import org.unrn.peliculas.model.dto.StockReservationRequest;
import org.unrn.peliculas.model.entity.Actor;
import org.unrn.peliculas.model.entity.Director;
import org.unrn.peliculas.model.entity.Pelicula;
import org.unrn.peliculas.repository.CatalogoOutboxRepository;
import org.unrn.peliculas.repository.PeliculaRepository;
import org.unrn.peliculas.repository.StockReservationRepository;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import({StockReservationService.class, CatalogoEventService.class,
        StockReservationConcurrencyTest.JacksonConfiguration.class})
@TestPropertySource(properties = "app.stock.reservations.ttl=PT15M")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class StockReservationConcurrencyTest {

    @Autowired
    private StockReservationService reservationService;
    @Autowired
    private PeliculaRepository peliculaRepository;
    @Autowired
    private StockReservationRepository reservationRepository;
    @Autowired
    private CatalogoOutboxRepository outboxRepository;

    @Test
    void dosReservasConcurrentesDeLaUltimaUnidadNoSobrevendenStock() throws Exception {
        Pelicula movie = peliculaRepository.saveAndFlush(pelicula());
        Long peliculaId = movie.toDTO().idPelicula();
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<Boolean> first = executor.submit(() ->
                    intentarReservar(peliculaId, "concurrent-checkout-1", ready, start));
            Future<Boolean> second = executor.submit(() ->
                    intentarReservar(peliculaId, "concurrent-checkout-2", ready, start));

            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            assertThat(List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(true, false);
        } finally {
            executor.shutdownNow();
        }

        assertThat(peliculaRepository.findById(peliculaId).orElseThrow().stock()).isZero();
        assertThat(reservationRepository.count()).isEqualTo(1);
        assertThat(outboxRepository.count()).isEqualTo(1);
    }

    private boolean intentarReservar(
            Long peliculaId, String checkoutId, CountDownLatch ready, CountDownLatch start) throws Exception {
        ready.countDown();
        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("No se liberó la barrera de inicio.");
        }
        try {
            reservationService.reservar(new StockReservationRequest(checkoutId,
                    List.of(new StockReservationRequest.Item(peliculaId, 1))));
            return true;
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode() != HttpStatus.CONFLICT) {
                throw exception;
            }
            return false;
        }
    }

    private static Pelicula pelicula() {
        return new Pelicula("Film de concurrencia", LocalDate.of(2020, 1, 1),
                List.of(new Actor("Actor de concurrencia")), List.of(new Director("Director de concurrencia")),
                Formato.DVD, Genero.Accion, "Sinopsis", "Nuevo",
                "chica.jpg", "grande.jpg", 100.0, 1);
    }

    @TestConfiguration
    static class JacksonConfiguration {
        @Bean
        ObjectMapper objectMapper() {
            return JsonMapper.builder().build();
        }
    }
}
