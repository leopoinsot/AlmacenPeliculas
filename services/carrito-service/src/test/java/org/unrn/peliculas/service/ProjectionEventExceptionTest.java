package org.unrn.peliculas.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectionEventExceptionTest {

    @Test
    void exponeMensajeYCausaEnSusConstructores() {
        ProjectionEventException basic = new ProjectionEventException("retry");
        IllegalStateException cause = new IllegalStateException("database");
        ProjectionEventException chained = new ProjectionEventException("failed", cause);

        assertThat(basic).hasMessage("retry");
        assertThat(chained).hasMessage("failed").hasCause(cause);
    }
}
