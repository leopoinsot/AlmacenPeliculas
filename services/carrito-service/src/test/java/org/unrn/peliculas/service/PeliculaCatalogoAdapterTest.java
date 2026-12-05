package org.unrn.peliculas.service;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.MediaType.APPLICATION_JSON;

class PeliculaCatalogoAdapterTest {

    @Test
    void consultaLaPeliculaRemotaYMapeaLaRespuesta() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://catalogo.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        PeliculaCatalogoAdapter adapter = new PeliculaCatalogoAdapter(builder.build());
        server.expect(requestTo("http://catalogo.test/peliculas/12"))
                .andExpect(method(GET))
                .andRespond(withSuccess("""
                        {"id":12,"titulo":"Film","actores":[],"directores":[],"formato":"DVD",
                         "genero":"Drama","sinopsis":"About","estado":"Nuevo",
                         "imagenChica":"small.jpg","imagenGrande":"large.jpg",
                         "precio":120.0,"precioFinal":120.0,"stock":4}
                        """, APPLICATION_JSON));

        assertThat(adapter.consultarPelicula(12L)).get()
                .extracting(pelicula -> pelicula.titulo()).isEqualTo("Film");
        server.verify();
    }

    @Test
    void devuelveVacioSiCatalogoRespondeNotFound() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://catalogo.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        PeliculaCatalogoAdapter adapter = new PeliculaCatalogoAdapter(builder.build());
        server.expect(requestTo("http://catalogo.test/peliculas/99"))
                .andRespond(withResourceNotFound());

        assertThat(adapter.consultarPelicula(99L)).isEmpty();
        server.verify();
    }
}
