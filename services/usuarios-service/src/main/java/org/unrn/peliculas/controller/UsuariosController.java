package org.unrn.peliculas.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.unrn.peliculas.model.dto.ClienteDTO;
import org.unrn.peliculas.service.ClienteIdentityService;

@RestController
@RequestMapping("/usuarios")
public class UsuariosController {

    private final ClienteIdentityService clienteIdentityService;

    public UsuariosController(ClienteIdentityService clienteIdentityService) {
        this.clienteIdentityService = clienteIdentityService;
    }

    @GetMapping("/me")
    public ClienteDTO obtenerPerfilActual(@AuthenticationPrincipal Jwt jwt) {
        return clienteIdentityService.obtenerPerfil(jwt);
    }
}
