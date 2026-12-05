package org.unrn.peliculas.model.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogoProjectionTest {

    @Test
    void aplicaSoloVersionesNuevasYConservaValoresSiLaActualizacionEsParcial() {
        CatalogoProjection projection = new CatalogoProjection(7L);
        assertThat(projection.aplicarPelicula("Film", "small.jpg", true, 12000L, "ARS", 1)).isTrue();
        assertThat(projection.aplicarPelicula("Viejo", "old.jpg", false, 1L, "USD", 1)).isFalse();
        assertThat(projection.aplicarPelicula(null, null, false, (Long) null, null, 2)).isTrue();

        assertThat(projection.titulo()).isEqualTo("Film");
        assertThat(projection.imagenChica()).isEqualTo("small.jpg");
        assertThat(projection.activo()).isFalse();
        assertThat(projection.precioCacheMinor()).isEqualTo(12000L);
        assertThat(projection.moneda()).isEqualTo("ARS");
        assertThat(projection.aplicarEliminacion(2)).isFalse();
        assertThat(projection.aplicarStock(5, 1)).isTrue();
        assertThat(projection.aplicarStock(4, 1)).isFalse();
        assertThat(projection.stockDisponible()).isEqualTo(5);
        assertThat(projection.peliculaId()).isEqualTo(7L);
        assertThat(projection.peliculaVersion()).isEqualTo(2);
        assertThat(projection.stockVersion()).isEqualTo(1);
    }

    @Test
    void proyeccionSinPrecioNiStockSeConvierteConValoresPorDefecto() {
        CatalogoProjection projection = new CatalogoProjection(8L);

        var dto = projection.toDTO();

        assertThat(dto.idPelicula()).isEqualTo(8L);
        assertThat(dto.precio()).isNull();
        assertThat(dto.stock()).isZero();
    }
}
