package org.unrn.peliculas.model.entity;

import org.junit.jupiter.api.Test;
import org.unrn.peliculas.model.dto.DirectorDTO;

import java.lang.reflect.Field;

import static org.assertj.core.api.Assertions.assertThat;

class DirectorTest {

    @Test
    void constructorYToDTO_conservanElNombreDelDirector() {
        Director director = new Director("Lana Wachowski");

        assertThat(director.getDirector()).isEqualTo("Lana Wachowski");
        assertThat(director.getIdDirector()).isNull();
        assertThat(director.toDTO()).isEqualTo(new DirectorDTO(null, "Lana Wachowski"));
    }

    @Test
    void toDTO_incluyeIdDeDirectorPersistido() throws ReflectiveOperationException {
        Director director = new Director("Lana Wachowski");
        Field id = Director.class.getDeclaredField("idDirector");
        id.setAccessible(true);
        id.set(director, 6L);

        assertThat(director.getIdDirector()).isEqualTo(6L);
        assertThat(director.toDTO()).isEqualTo(new DirectorDTO(6L, "Lana Wachowski"));
    }
}
