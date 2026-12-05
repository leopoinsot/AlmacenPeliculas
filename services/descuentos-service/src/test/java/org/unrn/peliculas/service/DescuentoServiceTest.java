package org.unrn.peliculas.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.server.ResponseStatusException;
import org.unrn.peliculas.config.DescuentosConfiguration;
import org.unrn.peliculas.model.dto.DescuentoRequest;
import org.unrn.peliculas.model.entity.Descuento;
import org.unrn.peliculas.repository.DescuentoRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import({DescuentoService.class, DescuentosConfiguration.class})
class DescuentoServiceTest {

    @Autowired
    private DescuentoService descuentoService;

    @Autowired
    private DescuentoRepository descuentoRepository;

    @Test
    void creaDescuentoPorcentualNoPublicadoYConsultaSoloVigentesPublicados() {
        LocalDateTime now = LocalDateTime.now();
        DescuentoRequest request = request(7L, "20", now.minusDays(1), now.plusDays(1));

        var creado = descuentoService.crear(request);
        assertThat(creado.porcentaje()).isEqualByComparingTo("20");
        assertThat(creado.publicado()).isFalse();

        descuentoService.alternarPublicacion(creado.idDescuento());
        descuentoRepository.saveAndFlush(descuento(8L, now.minusDays(1), now.minusSeconds(1), "50", true));
        descuentoRepository.saveAndFlush(descuento(9L, now.minusDays(1), now.plusDays(1), "30", false));

        assertThat(descuentoService.publicadosVigentes())
                .singleElement()
                .satisfies(dto -> {
                    assertThat(dto.peliculaId()).isEqualTo(7L);
                    assertThat(dto.porcentaje()).isEqualByComparingTo("20");
                    assertThat(dto.publicado()).isTrue();
                });
    }

    @Test
    void rechazaPorcentajesFueraDelRangoIdsInvalidosYFechasInvertidas() {
        LocalDateTime start = LocalDateTime.now();
        LocalDateTime end = start.plusDays(1);

        assertThatThrownBy(() -> descuentoService.crear(request(7L, "0", start, end)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("porcentaje");
        assertThatThrownBy(() -> descuentoService.crear(request(7L, "-1", start, end)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("porcentaje");
        assertThatThrownBy(() -> descuentoService.crear(request(7L, "100.01", start, end)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("porcentaje");
        assertThatThrownBy(() -> descuentoService.crear(request(null, "10", start, end)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("id de película");
        assertThatThrownBy(() -> descuentoService.crear(request(-1L, "10", start, end)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("id de película");
        assertThatThrownBy(() -> descuentoService.crear(request(7L, "10", start, start)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("período");
        assertThatThrownBy(() -> descuentoService.crear(request(7L, "10", end, start)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("período");
    }

    @Test
    void aceptaLosLimitesDePorcentajeUnoYCien() {
        LocalDateTime start = LocalDateTime.now();
        var minimo = descuentoService.crear(request(7L, "1", start, start.plusDays(1)));
        var maximo = descuentoService.crear(request(8L, "100", start, start.plusDays(1)));

        assertThat(minimo.porcentaje()).isEqualByComparingTo("1");
        assertThat(maximo.porcentaje()).isEqualByComparingTo("100");
        assertThat(minimo.publicado()).isFalse();
        assertThat(maximo.publicado()).isFalse();
    }

    @Test
    void editarPublicarDespublicarYEliminarDescuento() {
        LocalDateTime start = LocalDateTime.now().minusDays(1);
        LocalDateTime end = LocalDateTime.now().plusDays(2);
        var creado = descuentoService.crear(request(7L, "15", start, end));
        var publicado = descuentoService.alternarPublicacion(creado.idDescuento());
        assertThat(publicado.publicado()).isTrue();

        var editado = descuentoService.actualizar(creado.idDescuento(), request(12L, "25", start, end));
        assertThat(editado.peliculaId()).isEqualTo(12L);
        assertThat(editado.porcentaje()).isEqualByComparingTo("25");
        assertThat(editado.publicado()).isTrue();

        var despublicado = descuentoService.alternarPublicacion(creado.idDescuento());
        assertThat(despublicado.publicado()).isFalse();
        descuentoService.eliminar(creado.idDescuento());
        assertThat(descuentoService.todos()).isEmpty();
    }

    @Test
    void rechazaPublicarDescuentoVencidoYOperacionesSobreIdsInexistentes() {
        LocalDateTime start = LocalDateTime.now().minusDays(2);
        LocalDateTime end = LocalDateTime.now().minusDays(1);
        var vencido = descuentoService.crear(request(7L, "25", start, end));

        assertThatThrownBy(() -> descuentoService.alternarPublicacion(vencido.idDescuento()))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("vencido");
        assertThatThrownBy(() -> descuentoService.actualizar(999L, request(7L, "25", start, end)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("No existe");
        assertThatThrownBy(() -> descuentoService.alternarPublicacion(999L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("No existe");
        assertThatThrownBy(() -> descuentoService.eliminar(999L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("No existe");
    }

    @Test
    void consultaVigentesValidaIdsYRechazaDescuentosDuplicados() {
        LocalDateTime now = LocalDateTime.now();
        descuentoRepository.saveAllAndFlush(List.of(
                descuento(7L, now.minusDays(1), now.plusDays(1), "10", true),
                descuento(7L, now.minusHours(1), now.plusHours(1), "20", true)));

        assertThatThrownBy(() -> descuentoService.vigentes(List.of(7L)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("más de un descuento vigente");
        assertThatThrownBy(() -> descuentoService.vigentes(null))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> descuentoService.vigentes(List.of()))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> descuentoService.vigentes(List.of(0L)))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> descuentoService.vigentes(
                java.util.stream.LongStream.rangeClosed(1, 101).boxed().toList()))
                .isInstanceOf(ResponseStatusException.class);
    }

    private static DescuentoRequest request(
            Long peliculaId, String porcentaje, LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        return new DescuentoRequest(peliculaId, new BigDecimal(porcentaje), fechaInicio, fechaFin);
    }

    private static Descuento descuento(
            Long peliculaId, LocalDateTime start, LocalDateTime end, String porcentaje, boolean publicado) {
        Descuento descuento = new Descuento(peliculaId, start, end, new BigDecimal(porcentaje));
        if (publicado) {
            descuento.cambiarPublicado(true, LocalDateTime.MIN);
        }
        return descuento;
    }
}
