package org.unrn.peliculas.controller;

import jakarta.persistence.OptimisticLockException;
import org.junit.jupiter.api.Test;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.List;
import java.util.NoSuchElementException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void convierteConflictosDeConcurrenciaYDatosEn409() {
        assertConflict(handler.handleConcurrencyConflict(
                new ObjectOptimisticLockingFailureException("Pelicula", 1L)));
        assertConflict(handler.handleConcurrencyConflict(new OptimisticLockException()));
        assertConflict(handler.handleConcurrencyConflict(new DataIntegrityViolationException("duplicate")));
    }

    @Test
    void mapeaErroresDeValidacionYNotFoundYOcultaErroresInternos() {
        assertThat(handler.handleNotFound(new NoSuchElementException("missing")).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(handler.handleInvalidArgument(new IllegalArgumentException("bad")).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        BindingResult bindingResult = org.mockito.Mockito.mock(BindingResult.class);
        org.mockito.Mockito.when(bindingResult.getFieldErrors())
                .thenReturn(List.of(new FieldError("request", "titulo", "required")));
        MethodArgumentNotValidException validation =
                org.mockito.Mockito.mock(MethodArgumentNotValidException.class);
        org.mockito.Mockito.when(validation.getBindingResult()).thenReturn(bindingResult);
        var response = handler.handleValidation(validation);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().message()).isEqualTo("titulo: required");

        org.mockito.Mockito.when(bindingResult.getFieldErrors()).thenReturn(List.of());
        assertThat(handler.handleValidation(validation).getBody().message()).isEqualTo("Datos inválidos");
        assertThat(handler.handleUnexpected(new RuntimeException("secret")).getStatusCode())
                .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private static void assertConflict(org.springframework.http.ResponseEntity<ErrorResponse> response) {
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().message()).contains("por favor reintentá");
    }
}
