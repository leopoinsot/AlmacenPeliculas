package org.unrn.peliculas.service;

import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.unrn.peliculas.integration.catalogo.PeliculaCatalogoDTO;

import java.util.Optional;

@Component
public class PeliculaCatalogoAdapter implements CatalogoPort {

    private final RestClient restClient;

    public PeliculaCatalogoAdapter(RestClient catalogoRestClient) {
        this.restClient = catalogoRestClient;
    }

    @Override
    public Optional<PeliculaCatalogoDTO> consultarPelicula(Long peliculaId) {
        try {
            return Optional.ofNullable(restClient.get()
                    .uri("/peliculas/{id}", peliculaId)
                    .retrieve()
                    .body(PeliculaCatalogoDTO.class));
        } catch (HttpClientErrorException.NotFound exception) {
            return Optional.empty();
        }
    }
}
