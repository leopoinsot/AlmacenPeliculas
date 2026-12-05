package org.unrn.peliculas.model.entity;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RatingTest {

    @Test
    void validaLosDatosInmutablesYNormalizaElComentario() {
        Instant now = Instant.parse("2026-12-01T00:00:00Z");
        Rating rating = new Rating("subject-1", 42L, 5, "  Great film  ", now);

        assertThat(rating.keycloakSubject()).isEqualTo("subject-1");
        assertThat(rating.peliculaId()).isEqualTo(42L);
        assertThat(rating.estrellas()).isEqualTo(5);
        assertThat(rating.comentario()).isEqualTo("Great film");
        assertThat(rating.createdAt()).isEqualTo(now);
        assertThat(new Rating("subject-2", 7L, 1, " ", now).comentario()).isNull();
    }

    @Test
    void rechazaSubjectPeliculaEstrellasYComentariosInvalidos() {
        Instant now = Instant.now();
        assertThatThrownBy(() -> new Rating(" ", 42L, 3, null, now))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Rating("subject", 0L, 3, null, now))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Rating("subject", 42L, 6, null, now))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Rating("subject", 42L, 3, "x".repeat(2001), now))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
