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

    protected Actor() {
    }
    public Actor(String actor) {
        this.actor = actor;
    }

    public ActorDTO toDTO() {
        return new ActorDTO(this.idActor, this.actor);
    }
}
