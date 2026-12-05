package org.unrn.peliculas.model.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DescuentoLegacyTest {

    @Test
    void noPermitePublicarUnDescuentoMigradoSinPorcentaje() {
        assertThatThrownBy(() -> new Descuento().cambiarPublicado(true, LocalDateTime.now()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("porcentaje");
    }
}
