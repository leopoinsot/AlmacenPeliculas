package org.unrn.peliculas.model.dto;

import org.unrn.peliculas.model.entity.Rating;

import java.time.Instant;

public record RatingDTO(Long ratingId, Long peliculaId, int estrellas, String comentario, Instant createdAt) {

    public static RatingDTO from(Rating rating) {
        return new RatingDTO(
                rating.id(), rating.peliculaId(), rating.estrellas(), rating.comentario(), rating.createdAt());
    }
}
