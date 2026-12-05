package org.unrn.peliculas.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "ratings", uniqueConstraints = {
        @UniqueConstraint(name = "uk_rating_keycloak_subject_movie",
                columnNames = {"subject", "pelicula_id"})
})
public class Rating {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "subject", nullable = false, updatable = false)
    private String keycloakSubject;

    @Column(name = "pelicula_id", nullable = false, updatable = false)
    private Long peliculaId;

    @Column(nullable = false, updatable = false)
    private int estrellas;

    @Column(length = 2000, updatable = false)
    private String comentario;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Rating() {
    }

    public Rating(String keycloakSubject, Long peliculaId, int estrellas, String comentario, Instant createdAt) {
        if (keycloakSubject == null || keycloakSubject.isBlank()) {
            throw new IllegalArgumentException("El sub de usuario es obligatorio.");
        }
        if (peliculaId == null || peliculaId <= 0) {
            throw new IllegalArgumentException("El id de película debe ser positivo.");
        }
        if (estrellas < 1 || estrellas > 5) {
            throw new IllegalArgumentException("Las estrellas deben estar entre 1 y 5.");
        }
        if (comentario != null && comentario.length() > 2000) {
            throw new IllegalArgumentException("El comentario no debe superar 2000 caracteres.");
        }
        this.keycloakSubject = keycloakSubject;
        this.peliculaId = peliculaId;
        this.estrellas = estrellas;
        this.comentario = comentario == null || comentario.isBlank() ? null : comentario.trim();
        this.createdAt = createdAt;
    }

    public Long id() { return id; }
    public String keycloakSubject() { return keycloakSubject; }
    public Long peliculaId() { return peliculaId; }
    public int estrellas() { return estrellas; }
    public String comentario() { return comentario; }
    public Instant createdAt() { return createdAt; }
}
