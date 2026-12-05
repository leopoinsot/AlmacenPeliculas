package org.unrn.peliculas.controller;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;

import java.util.NoSuchElementException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void transformaExcepcionesDeDominioEn404Y400() {
        var notFound = handler.handleNoSuchElement(new NoSuchElementException("missing"));
        var badRequest = handler.handleIllegalArgument(new IllegalArgumentException("invalid"));

        assertThat(notFound.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(notFound.getBody().message()).isEqualTo("missing");
        assertThat(badRequest.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(badRequest.getBody().message()).isEqualTo("invalid");
    }

    @Test
    void transformaErroresDeValidacionYUsaMensajePredeterminadoCuandoNoHayCampos() {
        var errors = new BeanPropertyBindingResult(new Object(), "request");
        errors.addError(new FieldError("request", "titulo", "no puede estar vacío"));
        MethodArgumentNotValidException invalid = new MethodArgumentNotValidException(
                methodParameter(), errors);
        var response = handler.handleValidation(invalid);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().message()).isEqualTo("titulo: no puede estar vacío");

        var emptyErrors = handler.handleValidation(new MethodArgumentNotValidException(
                methodParameter(), new BeanPropertyBindingResult(new Object(), "request")));
        assertThat(emptyErrors.getBody().message()).isEqualTo("Datos inválidos");
    }

    @Test
    void conservaCodigoYMotivoDeResponseStatusException() {
        var response = handler.handleResponseStatus(
                new ResponseStatusException(HttpStatus.CONFLICT, "conflict"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().message()).isEqualTo("conflict");
    }

    @Test
    void transformaExcepcionesNoPrevistasEn500() {
        var response = handler.handleGeneric(new IllegalStateException("internal"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().message()).isEqualTo("Algo salió mal");
    }

    private static MethodParameter methodParameter() {
        try {
            return new MethodParameter(
                    GlobalExceptionHandlerTest.class.getDeclaredMethod("validatable", String.class), 0);
        } catch (NoSuchMethodException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private void validatable(String value) {
    }
}
