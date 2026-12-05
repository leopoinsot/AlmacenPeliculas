package org.unrn.peliculas.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;
import org.unrn.peliculas.model.dto.ActorDTO;
import org.unrn.peliculas.model.dto.DirectorDTO;
import org.unrn.peliculas.model.dto.PeliculaDTO;
import org.unrn.peliculas.model.exception.PeliculaNotFoundException;
import org.unrn.peliculas.service.IPeliculaService;
import org.unrn.peliculas.security.KeycloakGrantedAuthoritiesConverter;
import org.unrn.peliculas.security.SecurityConfiguration;
import org.unrn.peliculas.service.StockManager;
import tools.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PeliculaController.class)
@Import({SecurityConfiguration.class, KeycloakGrantedAuthoritiesConverter.class})
class PeliculaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private IPeliculaService peliculaService;
    @MockitoBean
    private StockManager stockManager;

    private SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor administradorAutenticado() {
        return jwt().authorities(
                new SimpleGrantedAuthority("movie-permission-read"),
                new SimpleGrantedAuthority("movie-permission-create"),
                new SimpleGrantedAuthority("movie-permission-update"),
                new SimpleGrantedAuthority("movie-permission-delete")
        );
    }

    private SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor rolAdministradorSinPermisos() {
        return jwt().authorities(new SimpleGrantedAuthority("catalogo:admin"));
    }

    private PeliculaDTO peliculaDeEjemplo(Long id) {
        return new PeliculaDTO(
                id, "Matrix", LocalDate.of(1999, 3, 31),
                List.of(new ActorDTO(1L, "Keanu Reeves")),
                List.of(new DirectorDTO(1L, "Lana Wachowski")),
                Formato.BlueRay, Genero.Ciencia_Ficcion,
                "Un hacker descubre la verdad sobre su realidad.",
                "Nuevo", "chica.jpg", "grande.jpg", 4999.99, 4999.99, 5);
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

    @Test
    void consultarCatalogo_sigueSiendoPublico() throws Exception {
        when(peliculaService.obtenerPeliculas(0)).thenReturn(List.of(peliculaDeEjemplo(1L)));

        mockMvc.perform(get("/peliculas").param("page", "0"))
                .andExpect(status().isOk());
    }

    @Test
    void descontarStock_requierePermisoDeCompraYRespondeSinContenido() throws Exception {
        mockMvc.perform(post("/peliculas/stock/descontar")
                        .with(jwt().authorities(new SimpleGrantedAuthority("cart-permission-purchase")))
                        .contentType("application/json")
                        .content("{\"1\":2}"))
                .andExpect(status().isNoContent());

        verify(stockManager).descontar(Map.of(1L, 2));
    }

    @Test
    void descontarStock_sinPermisoDeCompraDevuelve403() throws Exception {
        mockMvc.perform(post("/peliculas/stock/descontar")
                        .with(jwt().authorities(new SimpleGrantedAuthority("movie-permission-update")))
                        .contentType("application/json")
                        .content("{\"1\":2}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(stockManager);
    }

    // ---------- POST /peliculas ----------
    @Test
    void crearPelicula_devuelve201ConCuerpoCreado() throws Exception {
        PeliculaDTO entrada = peliculaDeEjemplo(null);
        PeliculaDTO creada = peliculaDeEjemplo(1L);
        when(peliculaService.crearPelicula(any(PeliculaDTO.class))).thenReturn(creada);

        mockMvc.perform(post("/peliculas")
                        .with(administradorAutenticado())
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(entrada)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idPelicula").value(1))
                .andExpect(jsonPath("$.titulo").value("Matrix"));
    }

    @Test
    void crearPelicula_clienteNoAdministrador_devuelve403() throws Exception {
        mockMvc.perform(post("/peliculas")
                        .with(jwt().authorities(new SimpleGrantedAuthority("carrito:cliente")))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(peliculaDeEjemplo(null))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(peliculaService);
    }

    @Test
    void crearPelicula_sinAutenticacion_devuelve401() throws Exception {
        mockMvc.perform(post("/peliculas")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(peliculaDeEjemplo(null))))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(peliculaService);
    }

    @Test
    void crearPelicula_rolFuncionalSinPermisoGranular_devuelve403() throws Exception {
        mockMvc.perform(post("/peliculas")
                        .with(rolAdministradorSinPermisos())
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(peliculaDeEjemplo(null))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(peliculaService);
    }

    // ---------- PUT /peliculas/{id} ----------

    @Test
    void actualizarPelicula_existente_devuelve200() throws Exception {
        PeliculaDTO actualizada = peliculaDeEjemplo(1L);
        when(peliculaService.actualizarPelicula(eq(1L), any(PeliculaDTO.class))).thenReturn(actualizada);

        mockMvc.perform(put("/peliculas/1")
                        .with(administradorAutenticado())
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
                        .with(administradorAutenticado())
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No existe película con id 99"));
    }

    // ---------- DELETE /peliculas/{id} ----------

    @Test
    void eliminarPelicula_existente_devuelve204() throws Exception {
        doNothing().when(peliculaService).eliminarPelicula(1L);

        mockMvc.perform(delete("/peliculas/1").with(administradorAutenticado()))
                .andExpect(status().isNoContent());

        verify(peliculaService).eliminarPelicula(1L);
    }

    @Test
    void eliminarPelicula_inexistente_devuelve404() throws Exception {
        doThrow(new PeliculaNotFoundException("No existe película con id 99"))
                .when(peliculaService).eliminarPelicula(99L);

        mockMvc.perform(delete("/peliculas/99").with(administradorAutenticado()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No existe película con id 99"));
    }

    // ---------- ACTORES ----------

    @Test
    void obtenerActores_devuelve200ConLista() throws Exception {
        when(peliculaService.obtenerActores()).thenReturn(List.of(new ActorDTO(1L, "Keanu Reeves")));

        mockMvc.perform(get("/peliculas/actores")
                        .with(administradorAutenticado()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].actor").value("Keanu Reeves"));

        verify(peliculaService).obtenerActores();
    }

    @Test
    void obtenerActores_sinAutenticacion_esPublico() throws Exception {
        when(peliculaService.obtenerActores()).thenReturn(List.of(new ActorDTO(1L, "Keanu Reeves")));

        mockMvc.perform(get("/peliculas/actores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].actor").value("Keanu Reeves"));
        verify(peliculaService).obtenerActores();
    }

    @Test
    void crearActor_devuelve201ConCuerpoCreado() throws Exception {
        ActorDTO entrada = new ActorDTO(null, "Tom Cruise");
        ActorDTO creado = new ActorDTO(10L, "Tom Cruise");
        when(peliculaService.crearActor(any(ActorDTO.class))).thenReturn(creado);

        mockMvc.perform(post("/peliculas/actores")
                        .with(administradorAutenticado())
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(entrada)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idActor").value(10))
                .andExpect(jsonPath("$.actor").value("Tom Cruise"));
    }

    @Test
    void eliminarActor_existente_devuelve204() throws Exception {
        doNothing().when(peliculaService).eliminarActor(1L);

        mockMvc.perform(delete("/peliculas/actores/1").with(administradorAutenticado()))
                .andExpect(status().isNoContent());

        verify(peliculaService).eliminarActor(1L);
    }

    @Test
    void eliminarActor_inexistente_devuelve404() throws Exception {
        doThrow(new NoSuchElementException("No existe actor con id 99"))
                .when(peliculaService).eliminarActor(99L);

        mockMvc.perform(delete("/peliculas/actores/99").with(administradorAutenticado()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No existe actor con id 99"));
    }

    // ---------- DIRECTORES ----------

    @Test
    void obtenerDirectores_devuelve200ConLista() throws Exception {
        when(peliculaService.obtenerDirectores()).thenReturn(List.of(new DirectorDTO(1L, "Christopher Nolan")));

        mockMvc.perform(get("/peliculas/directores")
                        .with(administradorAutenticado()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].director").value("Christopher Nolan"));

        verify(peliculaService).obtenerDirectores();
    }

    @Test
    void obtenerDirectores_sinAutenticacion_esPublico() throws Exception {
        when(peliculaService.obtenerDirectores()).thenReturn(List.of(new DirectorDTO(1L, "Christopher Nolan")));

        mockMvc.perform(get("/peliculas/directores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].director").value("Christopher Nolan"));

        verify(peliculaService).obtenerDirectores();
    }

    @Test
    void crearPelicula_aceptaRatingsNulosEnRequest() throws Exception {
        PeliculaDTO creada = peliculaDeEjemplo(1L);
        when(peliculaService.crearPelicula(any(PeliculaDTO.class))).thenReturn(creada);

        mockMvc.perform(post("/peliculas")
                        .with(administradorAutenticado())
                        .contentType("application/json")
                        .content("""
                                {
                                  "titulo": "Matrix",
                                  "fechaSalida": "1999-03-31",
                                  "actores": [{"idActor": 1, "actor": "Keanu Reeves"}],
                                  "directores": [{"idDirector": 1, "director": "Lana Wachowski"}],
                                  "formato": "BlueRay",
                                  "genero": "Ciencia_Ficcion",
                                  "sinopsis": "Un hacker descubre la verdad sobre su realidad.",
                                  "condicion": "Nuevo",
                                  "imagenChica": "chica.jpg",
                                  "imagenGrande": "grande.jpg",
                                  "precio": 4999.99,
                                  "stock": 5,
                                  "promedioValoraciones": null,
                                  "cantidadValoraciones": null
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.promedioValoraciones").value(0.0))
                .andExpect(jsonPath("$.cantidadValoraciones").value(0));

        var captor = org.mockito.ArgumentCaptor.forClass(PeliculaDTO.class);
        verify(peliculaService).crearPelicula(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().promedioValoraciones()).isNull();
        org.assertj.core.api.Assertions.assertThat(captor.getValue().cantidadValoraciones()).isNull();
    }

    @Test
    void crearDirector_devuelve201ConCuerpoCreado() throws Exception {
        DirectorDTO entrada = new DirectorDTO(null, "Quentin Tarantino");
        DirectorDTO creado = new DirectorDTO(20L, "Quentin Tarantino");
        when(peliculaService.crearDirector(any(DirectorDTO.class))).thenReturn(creado);

        mockMvc.perform(post("/peliculas/directores")
                        .with(administradorAutenticado())
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(entrada)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idDirector").value(20))
                .andExpect(jsonPath("$.director").value("Quentin Tarantino"));
    }

    @Test
    void eliminarDirector_existente_devuelve204() throws Exception {
        doNothing().when(peliculaService).eliminarDirector(1L);

        mockMvc.perform(delete("/peliculas/directores/1").with(administradorAutenticado()))
                .andExpect(status().isNoContent());

        verify(peliculaService).eliminarDirector(1L);
    }

    @Test
    void eliminarDirector_inexistente_devuelve404() throws Exception {
        doThrow(new NoSuchElementException("No existe director con id 99"))
                .when(peliculaService).eliminarDirector(99L);

        mockMvc.perform(delete("/peliculas/directores/99").with(administradorAutenticado()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No existe director con id 99"));
    }
}