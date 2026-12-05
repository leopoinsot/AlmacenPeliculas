package org.unrn.peliculas.model.event;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PeliculaActualizadaPayloadTest {

    @Test
    void conservaTodosLosCamposDelEventoDeActualizacion() {
        PeliculaActualizadaPayload payload = new PeliculaActualizadaPayload(
                7L, "Film", "small.jpg", true, 12345L, "ARS", 4L);
        PeliculaActualizadaPayload same = new PeliculaActualizadaPayload(
                7L, "Film", "small.jpg", true, 12345L, "ARS", 4L);

        assertThat(payload.peliculaId()).isEqualTo(7L);
        assertThat(payload.titulo()).isEqualTo("Film");
        assertThat(payload.imagenChica()).isEqualTo("small.jpg");
        assertThat(payload.activo()).isTrue();
        assertThat(payload.precioCacheMinor()).isEqualTo(12345L);
        assertThat(payload.moneda()).isEqualTo("ARS");
        assertThat(payload.peliculaVersion()).isEqualTo(4L);
        assertThat(payload).isEqualTo(same);
        assertThat(payload.hashCode()).isEqualTo(same.hashCode());
        assertThat(payload.toString()).contains("Film");
    }
}
