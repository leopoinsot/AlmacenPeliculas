package org.unrn.peliculas.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.unrn.peliculas.model.dto.RatingDTO;
import org.unrn.peliculas.model.dto.RatingRequest;
import org.unrn.peliculas.security.KeycloakGrantedAuthoritiesConverter;
import org.unrn.peliculas.security.SecurityConfiguration;
import org.unrn.peliculas.service.RatingService;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RatingsController.class)
@Import({SecurityConfiguration.class, KeycloakGrantedAuthoritiesConverter.class})
class RatingsControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private RatingService ratingService;

    @Test
    void crearYConsultarRatingsRequiereAutenticacionKeycloak() throws Exception {
        when(ratingService.crear(eq(42L), any(RatingRequest.class), any()))
                .thenReturn(new RatingDTO(3L, 42L, 5, "Comentario", Instant.parse("2026-12-02T00:00:00Z")));
        when(ratingService.porPelicula(42L)).thenReturn(List.of(
                new RatingDTO(3L, 42L, 5, "Comentario", Instant.parse("2026-12-02T00:00:00Z"))));

        mockMvc.perform(post("/ratings/peliculas/42")
                        .with(jwt().jwt(jwt -> jwt.subject("subject-1")))
                        .contentType("application/json")
                        .content("{\"estrellas\":5,\"comentario\":\"Comentario\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.peliculaId").value(42))
                .andExpect(jsonPath("$.estrellas").value(5));

        mockMvc.perform(get("/ratings/peliculas/42").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ratingId").value(3));

        verify(ratingService).crear(eq(42L), any(RatingRequest.class), any());
    }

    @Test
    void noPermiteCrearRatingSinToken() throws Exception {
        mockMvc.perform(post("/ratings/peliculas/42")
                        .contentType("application/json")
                        .content("{\"estrellas\":5}"))
                .andExpect(status().isUnauthorized());
    }
}
