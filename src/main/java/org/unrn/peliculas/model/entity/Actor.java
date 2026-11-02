package org.unrn.peliculas.model.entity;

import jakarta.persistence.*;
import org.unrn.peliculas.model.dto.ActorDTO;

@Entity
@Table(name = "actor")
public class Actor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_actor")
    private Long idActor;
    @Column(name = "actor", nullable = false, unique = true)
    private String actor;

    /* Si se necesita listar películas del actor (actor.getPeliculas()), hay que agregar:
    @ManyToMany(mappedBy = "actores")
    private List<Pelicula> peliculas = new ArrayList<>();*/

    protected Actor() {
    }

    public Actor(String actor) {
        this.actor = actor;
    }

    public Long getIdActor() {
        return idActor;
    }

    public String getActor() {
        return actor;
    }

    public ActorDTO toDTO() {
        return new ActorDTO(this.idActor, this.actor);
    }
}
