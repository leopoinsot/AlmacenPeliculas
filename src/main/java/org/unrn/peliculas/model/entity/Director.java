package org.unrn.peliculas.model.entity;

import jakarta.persistence.*;
import org.unrn.peliculas.model.dto.DirectorDTO;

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

    public DirectorDTO toDTO() {
        return new DirectorDTO(this.idDirector, this.director);
    }
}
