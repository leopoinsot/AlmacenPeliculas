package org.unrn.peliculas.model.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DescuentoTest {

    @Test
    void constructorPublicoCreaDescuento() {
        assertThat(new Descuento()).isNotNull();
    }
}
