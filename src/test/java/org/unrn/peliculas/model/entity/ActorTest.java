package org.unrn.peliculas.model.entity;

import org.junit.jupiter.api.Test;
import org.unrn.peliculas.model.dto.ActorDTO;

import java.lang.reflect.Field;

import static org.assertj.core.api.Assertions.assertThat;

class ActorTest {

    @Test
    void constructorYToDTO_conservanElNombreDelActor() {
        Actor actor = new Actor("Keanu Reeves");

        assertThat(actor.getActor()).isEqualTo("Keanu Reeves");
        assertThat(actor.getIdActor()).isNull();
        assertThat(actor.toDTO()).isEqualTo(new ActorDTO(null, "Keanu Reeves"));
    }

    @Test
    void toDTO_incluyeIdDeActorPersistido() throws ReflectiveOperationException {
        Actor actor = new Actor("Keanu Reeves");
        Field id = Actor.class.getDeclaredField("idActor");
        id.setAccessible(true);
        id.set(actor, 5L);

        assertThat(actor.getIdActor()).isEqualTo(5L);
        assertThat(actor.toDTO()).isEqualTo(new ActorDTO(5L, "Keanu Reeves"));
    }
}
