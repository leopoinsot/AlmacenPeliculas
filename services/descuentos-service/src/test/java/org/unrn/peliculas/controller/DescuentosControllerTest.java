package org.unrn.peliculas.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.unrn.peliculas.model.dto.DescuentoDTO;
import org.unrn.peliculas.model.dto.DescuentoRequest;
import org.unrn.peliculas.security.KeycloakGrantedAuthoritiesConverter;
import org.unrn.peliculas.security.SecurityConfiguration;
import org.unrn.peliculas.service.DescuentoService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.core.authority.AuthorityUtils.createAuthorityList;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DescuentosController.class)
@Import({SecurityConfiguration.class, KeycloakGrantedAuthoritiesConverter.class})
class DescuentosControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DescuentoService descuentoService;

    @Test
    void consultaVigentesRequiereTokenYDevuelvePorcentaje() throws Exception {
        when(descuentoService.vigentes(List.of(7L))).thenReturn(List.of(dto(3L, 7L, "20", true)));

        mockMvc.perform(get("/descuentos/vigentes").param("peliculaIds", "7").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].peliculaId").value(7))
                .andExpect(jsonPath("$[0].porcentaje").value(20));

        verify(descuentoService).vigentes(List.of(7L));
    }

    @Test
    void creaDescuentoPorcentualEnBorradorYRequierePermisoAdministrativo() throws Exception {
        when(descuentoService.crear(any(DescuentoRequest.class))).thenReturn(dto(3L, 7L, "25", false));
        String request = """
                {
                  "peliculaId": 7,
                  "porcentaje": 25,
                  "fechaInicio": "2026-12-01T00:00:00",
                  "fechaFin": "2026-12-03T00:00:00"
                }
                """;

        mockMvc.perform(post("/descuentos")
                        .with(jwt().authorities(createAuthorityList("movie-permission-create")))
                        .contentType("application/json")
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.peliculaId").value(7))
                .andExpect(jsonPath("$.porcentaje").value(25))
                .andExpect(jsonPath("$.publicado").value(false));

        mockMvc.perform(post("/descuentos").with(jwt()).contentType("application/json").content(request))
                .andExpect(status().isForbidden());
    }

    @Test
    void publicadosEsPublicoYDevuelveDescuentosVigentesPublicados() throws Exception {
        when(descuentoService.publicadosVigentes()).thenReturn(List.of(dto(4L, 12L, "50", true)));

        mockMvc.perform(get("/descuentos/publicados"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].peliculaId").value(12))
                .andExpect(jsonPath("$[0].porcentaje").value(50));

        verify(descuentoService).publicadosVigentes();
    }

    @Test
    void consultaAdministrativaRequierePermisoDeLectura() throws Exception {
        when(descuentoService.todos()).thenReturn(List.of());
        mockMvc.perform(get("/descuentos")
                        .with(jwt().authorities(createAuthorityList("movie-permission-create"))))
                .andExpect(status().isOk());
        mockMvc.perform(get("/descuentos").with(jwt()))
                .andExpect(status().isForbidden());
    }

    @Test
    void actualizaPublicaYEliminaConPermisosAdministrativos() throws Exception {
        when(descuentoService.actualizar(any(), any())).thenReturn(dto(3L, 12L, "30", false));
        when(descuentoService.alternarPublicacion(3L)).thenReturn(dto(3L, 12L, "30", true));
        String request = """
                {
                  "peliculaId": 12,
                  "porcentaje": 30,
                  "fechaInicio": "2026-12-01T00:00:00",
                  "fechaFin": "2026-12-03T00:00:00"
                }
                """;

        mockMvc.perform(put("/descuentos/3")
                        .with(jwt().authorities(createAuthorityList("ROLE_catalogo:admin")))
                        .contentType("application/json")
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.porcentaje").value(30));

        mockMvc.perform(post("/descuentos/3/publicar")
                        .with(jwt().authorities(createAuthorityList("ROLE_administradores"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicado").value(true));
        mockMvc.perform(patch("/descuentos/3/publicar")
                        .with(jwt().authorities(createAuthorityList("movie-permission-create"))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/descuentos/3/publicar").with(jwt()))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/descuentos/3")
                        .with(jwt().authorities(createAuthorityList("movie-permission-delete"))))
                .andExpect(status().isNoContent());
        verify(descuentoService).eliminar(3L);
    }

    private static DescuentoDTO dto(Long id, Long peliculaId, String porcentaje, boolean publicado) {
        return new DescuentoDTO(id, peliculaId, new BigDecimal(porcentaje),
                LocalDateTime.parse("2026-12-01T00:00:00"),
                LocalDateTime.parse("2026-12-03T00:00:00"), publicado);
    }
}
