package org.unrn.peliculas.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;
import org.unrn.peliculas.model.dto.StockReservationRequest;
import org.unrn.peliculas.model.entity.Actor;
import org.unrn.peliculas.model.entity.Director;
import org.unrn.peliculas.model.entity.Pelicula;
import org.unrn.peliculas.model.entity.StockReservation.ReservationStatus;
import org.unrn.peliculas.repository.CatalogoOutboxRepository;
import org.unrn.peliculas.repository.PeliculaRepository;
import org.unrn.peliculas.repository.StockReservationRepository;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import({StockReservationService.class, CatalogoEventService.class,
        StockReservationServiceTest.JacksonTestConfiguration.class})
@TestPropertySource(properties = "app.stock.reservations.ttl=PT0.05S")
class StockReservationServiceTest {

    @Autowired
    private StockReservationService reservationService;
    @Autowired
    private PeliculaRepository peliculaRepository;
    @Autowired
    private StockReservationRepository reservationRepository;
    @Autowired
    private CatalogoOutboxRepository outboxRepository;

    @Test
    void reservaEsAtomicaIdempotenteYConfirmarNoDescuentaElStockDosVeces() {
        Pelicula movie = peliculaRepository.saveAndFlush(pelicula(7));
        var request = new StockReservationRequest("checkout-1",
                List.of(new StockReservationRequest.Item(movie.toDTO().idPelicula(), 2)));

        var first = reservationService.reservar(request);
        var duplicate = reservationService.reservar(request);
        assertThat(first.status()).isEqualTo(ReservationStatus.ACTIVE);
        assertThat(duplicate.status()).isEqualTo(ReservationStatus.ACTIVE);
        assertThat(stock(movie)).isEqualTo(5);
        assertThat(motivos()).containsExactly("RESERVA");

        var confirmed = reservationService.confirmar("checkout-1");
        var confirmedAgain = reservationService.confirmar("checkout-1");
        assertThat(confirmed.status()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(confirmedAgain.status()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(stock(movie)).isEqualTo(5);
        assertThat(motivos()).containsExactly("RESERVA", "RESERVA_CONFIRMADA");
    }

    @Test
    void liberarDevuelveStockUnaSolaVezYRechazaLiberarUnaReservaConfirmada() {
        Pelicula movie = peliculaRepository.saveAndFlush(pelicula(4));
        reservationService.reservar(request(movie, "checkout-2", 3));

        var released = reservationService.liberar("checkout-2");
        reservationService.liberar("checkout-2");
        assertThat(released.status()).isEqualTo(ReservationStatus.RELEASED);
        assertThat(stock(movie)).isEqualTo(4);
        assertThat(motivos()).containsExactly("RESERVA", "RESERVA_LIBERADA");

        reservationService.reservar(request(movie, "checkout-2b", 1));
        reservationService.confirmar("checkout-2b");
        assertThatThrownBy(() -> reservationService.liberar("checkout-2b"))
                .hasMessageContaining("No se puede liberar una reserva confirmada");
        assertThat(stock(movie)).isEqualTo(3);
    }

    @Test
    void expiracionAutomaticaLiberaUnidadesYPublicaElMotivoCorrecto() throws InterruptedException {
        Pelicula movie = peliculaRepository.saveAndFlush(pelicula(5));
        reservationService.reservar(request(movie, "checkout-3", 2));
        Thread.sleep(100);

        reservationService.expirarVencidas();

        assertThat(reservationRepository.findById("checkout-3").orElseThrow().status())
                .isEqualTo(ReservationStatus.EXPIRED);
        assertThat(stock(movie)).isEqualTo(5);
        assertThat(motivos()).containsExactly("RESERVA", "RESERVA_LIBERADA");
    }

    @Test
    void checkoutIdNoPuedeReutilizarseParaOtroConjuntoDeUnidades() {
        Pelicula movie = peliculaRepository.saveAndFlush(pelicula(5));
        reservationService.reservar(request(movie, "checkout-4", 1));

        assertThatThrownBy(() -> reservationService.reservar(request(movie, "checkout-4", 2)))
                .hasMessageContaining("checkoutId ya fue utilizado");
        assertThat(stock(movie)).isEqualTo(4);
    }

    @Test
    void validaCheckoutIdItemsPeliculasExistentesYStockDisponible() {
        assertThatThrownBy(() -> reservationService.reservar(null))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
        assertThatThrownBy(() -> reservationService.reservar(new StockReservationRequest(" ",
                List.of(new StockReservationRequest.Item(1L, 1)))))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
        assertThatThrownBy(() -> reservationService.reservar(new StockReservationRequest("empty", List.of())))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
        assertThatThrownBy(() -> reservationService.reservar(new StockReservationRequest("null-item",
                java.util.Arrays.asList((StockReservationRequest.Item) null))))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
        assertThatThrownBy(() -> reservationService.reservar(new StockReservationRequest("invalid-item",
                List.of(new StockReservationRequest.Item(null, 1)))))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
        assertThatThrownBy(() -> reservationService.reservar(new StockReservationRequest("invalid-count",
                List.of(new StockReservationRequest.Item(1L, 0)))))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
        assertThatThrownBy(() -> reservationService.reservar(new StockReservationRequest("unknown",
                List.of(new StockReservationRequest.Item(999L, 1)))))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class)
                .hasMessageContaining("No existe película");

        Pelicula movie = peliculaRepository.saveAndFlush(pelicula(1));
        assertThatThrownBy(() -> reservationService.reservar(request(movie, "low-stock", 2)))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class)
                .hasMessageContaining("No hay suficiente stock");
    }

    private StockReservationRequest request(Pelicula movie, String checkoutId, int quantity) {
        return new StockReservationRequest(checkoutId,
                List.of(new StockReservationRequest.Item(movie.toDTO().idPelicula(), quantity)));
    }

    private int stock(Pelicula movie) {
        return peliculaRepository.findById(movie.toDTO().idPelicula()).orElseThrow().stock();
    }

    private List<String> motivos() {
        return outboxRepository.findAll().stream()
                .map(event -> event.eventJson().replaceAll("(?s).*\"motivo\":\"([^\"]+)\".*", "$1"))
                .toList();
    }

    private static Pelicula pelicula(int stock) {
        return new Pelicula("Film " + stock, LocalDate.of(2020, 1, 1),
                List.of(new Actor("Actor " + stock)), List.of(new Director("Director " + stock)),
                Formato.DVD, Genero.Accion, "Sinopsis", "Nuevo",
                "chica.jpg", "grande.jpg", 100.0, stock);
    }

    @TestConfiguration
    static class JacksonTestConfiguration {
        @Bean
        ObjectMapper objectMapper() {
            return JsonMapper.builder().build();
        }
    }
}
