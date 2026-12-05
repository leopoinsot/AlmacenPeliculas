package org.unrn.peliculas.controller;

import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void convierteErroresDeClienteYNoEncontradoEnRespuestasEspecificas() {
        var notFound = handler.handleNoSuchElement(new NoSuchElementException("missing"));
        var badRequest = handler.handleIllegalArgument(new IllegalArgumentException("invalid"));
        var internalError = handler.handleGeneric(new IllegalStateException("private details"));

        assertThat(notFound.getStatusCode().value()).isEqualTo(404);
        assertThat(notFound.getBody().mensaje()).isEqualTo("missing");
        assertThat(badRequest.getStatusCode().value()).isEqualTo(400);
        assertThat(badRequest.getBody().mensaje()).isEqualTo("invalid");
        assertThat(internalError.getStatusCode().value()).isEqualTo(500);
        assertThat(internalError.getBody().mensaje()).isEqualTo("Algo salió mal");
    }
}
