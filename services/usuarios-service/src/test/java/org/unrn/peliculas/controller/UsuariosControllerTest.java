package org.unrn.peliculas.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.unrn.peliculas.model.dto.ClienteDTO;
import org.unrn.peliculas.security.KeycloakGrantedAuthoritiesConverter;
import org.unrn.peliculas.security.SecurityConfiguration;
import org.unrn.peliculas.service.ClienteIdentityService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UsuariosController.class)
@Import({SecurityConfiguration.class, KeycloakGrantedAuthoritiesConverter.class})
class UsuariosControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ClienteIdentityService clienteIdentityService;

    @Test
    void devuelveElPerfilDelJwtAutenticado() throws Exception {
        when(clienteIdentityService.obtenerPerfil(any()))
                .thenReturn(new ClienteDTO(17L, "Ana", "Lopez", "ana@example.test"));

        mockMvc.perform(get("/usuarios/me").with(jwt().jwt(jwt -> jwt.subject("subject-1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idCliente").value(17))
                .andExpect(jsonPath("$.nombre").value("Ana"))
                .andExpect(jsonPath("$.apellido").value("Lopez"))
                .andExpect(jsonPath("$.email").value("ana@example.test"));

        verify(clienteIdentityService).obtenerPerfil(argThat(jwt -> "subject-1".equals(jwt.getSubject())));
    }

    @Test
    void requiereUnJwtValidoParaConsultarElPerfil() throws Exception {
        mockMvc.perform(get("/usuarios/me"))
                .andExpect(status().isUnauthorized());
    }
}
