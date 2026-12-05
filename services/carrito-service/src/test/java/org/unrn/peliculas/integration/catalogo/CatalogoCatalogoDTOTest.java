package org.unrn.peliculas.integration.catalogo;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogoCatalogoDTOTest {

    @Test
    void conservaIdentificadoresDeActorYDirectorDelCatalogo() {
        ActorCatalogoDTO actor = new ActorCatalogoDTO(2L, "Actor");
        DirectorCatalogoDTO director = new DirectorCatalogoDTO(3L, "Director");

        assertThat(actor.idActor()).isEqualTo(2L);
        assertThat(actor.actor()).isEqualTo("Actor");
        assertThat(director.idDirector()).isEqualTo(3L);
        assertThat(director.director()).isEqualTo("Director");
    }
}
