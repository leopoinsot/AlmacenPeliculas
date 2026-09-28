package org.unrn.peliculas.model.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "director")
public class Director {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_director")
    private Long idDirector;
    @Column(name = "director", nullable = false, unique = true)
    private String director;

    protected Director() {
    }

    public Director(String director) {
        this.director = director;
    }

    public Long getIdDirector() {
        return idDirector;
    }

    public String getDirector() {
        return director;
    }
}
