package org.unrn.peliculas.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;
import org.unrn.peliculas.model.dto.ActorDTO;
import org.unrn.peliculas.model.dto.DirectorDTO;
import org.unrn.peliculas.model.dto.PeliculaDTO;
import org.unrn.peliculas.model.exception.PeliculaNotFoundException;
import org.unrn.peliculas.service.IPeliculaService;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PeliculaController.class)
class PeliculaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private IPeliculaService peliculaService;

    private PeliculaDTO peliculaDeEjemplo(Long id) {
        return new PeliculaDTO(
                id, "Matrix", LocalDate.of(1999, 3, 31),
                List.of(new ActorDTO(1L, "Keanu Reeves")),
                List.of(new DirectorDTO(1L, "Lana Wachowski")),
                Formato.BlueRay, Genero.Ciencia_Ficcion,
                "Un hacker descubre la verdad sobre su realidad.",
                "Nuevo", "chica.jpg", "grande.jpg", 4999.99, 5);
    }

    // ---------- GET /peliculas ----------

    @Test
    void obtenerPeliculas_pageValido_devuelve200ConLista() throws Exception {
        when(peliculaService.obtenerPeliculas(0)).thenReturn(List.of(peliculaDeEjemplo(1L)));

        mockMvc.perform(get("/peliculas").param("page", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].titulo").value("Matrix"));

        verify(peliculaService).obtenerPeliculas(0);
    }

    @Test
    void obtenerPeliculas_pageNegativo_devuelve400() throws Exception {
        mockMvc.perform(get("/peliculas").param("page", "-1"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(peliculaService);
    }

    // ---------- GET /peliculas/{id} ----------

    @Test
    void obtenerPelicula_existente_devuelve200() throws Exception {
        when(peliculaService.obtenerPelicula(1L)).thenReturn(peliculaDeEjemplo(1L));

        mockMvc.perform(get("/peliculas/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idPelicula").value(1))
                .andExpect(jsonPath("$.titulo").value("Matrix"));
    }

    @Test
    void obtenerPelicula_inexistente_devuelve404() throws Exception {
        when(peliculaService.obtenerPelicula(99L))
                .thenThrow(new NoSuchElementException("No existe película con id 99"));

        mockMvc.perform(get("/peliculas/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No existe película con id 99"));
    }

    // ---------- POST /peliculas ----------

    @Test
    void crearPelicula_devuelve201ConCuerpoCreado() throws Exception {
        PeliculaDTO entrada = peliculaDeEjemplo(null);
        PeliculaDTO creada = peliculaDeEjemplo(1L);
        when(peliculaService.crearPelicula(any(PeliculaDTO.class))).thenReturn(creada);

        mockMvc.perform(post("/peliculas")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(entrada)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idPelicula").value(1))
                .andExpect(jsonPath("$.titulo").value("Matrix"));
    }

    // ---------- PUT /peliculas/{id} ----------

    @Test
    void actualizarPelicula_existente_devuelve200() throws Exception {
        PeliculaDTO actualizada = peliculaDeEjemplo(1L);
        when(peliculaService.actualizarPelicula(eq(1L), any(PeliculaDTO.class))).thenReturn(actualizada);

        mockMvc.perform(put("/peliculas/1")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(actualizada)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Matrix"));
    }

    @Test
    void actualizarPelicula_inexistente_devuelve404() throws Exception {
        PeliculaDTO dto = peliculaDeEjemplo(99L);
        when(peliculaService.actualizarPelicula(eq(99L), any(PeliculaDTO.class)))
                .thenThrow(new PeliculaNotFoundException("No existe película con id 99"));

        mockMvc.perform(put("/peliculas/99")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No existe película con id 99"));
    }

    // ---------- DELETE /peliculas/{id} ----------

    @Test
    void eliminarPelicula_existente_devuelve204() throws Exception {
        doNothing().when(peliculaService).eliminarPelicula(1L);

        mockMvc.perform(delete("/peliculas/1"))
                .andExpect(status().isNoContent());

        verify(peliculaService).eliminarPelicula(1L);
    }

    @Test
    void eliminarPelicula_inexistente_devuelve404() throws Exception {
        doThrow(new PeliculaNotFoundException("No existe película con id 99"))
                .when(peliculaService).eliminarPelicula(99L);

        mockMvc.perform(delete("/peliculas/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No existe película con id 99"));
    }
}