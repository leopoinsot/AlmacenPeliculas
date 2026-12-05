package org.unrn.peliculas.service;

public class ProjectionEventException extends RuntimeException {
    public ProjectionEventException(String message) {
        super(message);
    }

    public ProjectionEventException(String message, Throwable cause) {
        super(message, cause);
    }
}
