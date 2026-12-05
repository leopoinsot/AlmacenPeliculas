package org.unrn.peliculas.model.event;

public record RatingCreatedPayload(String ratingId, Long peliculaId, int estrellas) {
}
