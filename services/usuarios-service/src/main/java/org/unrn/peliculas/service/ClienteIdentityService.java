package org.unrn.peliculas.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.unrn.peliculas.model.dto.ClienteDTO;
import org.unrn.peliculas.model.entity.Cliente;
import org.unrn.peliculas.repository.ClienteRepository;

@Service
public class ClienteIdentityService {

    private final ClienteRepository clienteRepository;

    public ClienteIdentityService(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    @Transactional
    public ClienteDTO obtenerPerfil(Jwt jwt) {
        String subject = claimObligatorio(jwt, "sub");
        Cliente cliente = clienteRepository.findByKeycloakSubject(subject)
                .map(existing -> sincronizarPerfilExistente(existing, jwt))
                .orElseGet(() -> crearPerfil(subject, jwt));
        return ClienteDTO.from(clienteRepository.save(cliente));
    }

    private Cliente sincronizarPerfilExistente(Cliente cliente, Jwt jwt) {
        String email = Boolean.TRUE.equals(jwt.getClaim("email_verified"))
                ? claimOpcional(jwt, "email", cliente.email())
                : cliente.email();
        cliente.sincronizarPerfil(
                claimOpcional(jwt, "given_name", cliente.nombre()),
                claimOpcional(jwt, "family_name", cliente.apellido()),
                email);
        return cliente;
    }

    private Cliente crearPerfil(String subject, Jwt jwt) {
        String nombre = claimObligatorio(jwt, "given_name");
        String apellido = claimObligatorio(jwt, "family_name");
        String email = claimObligatorio(jwt, "email");
        Cliente cliente = obtenerPerfilNoVinculado(subject, nombre, apellido, email, jwt);
        cliente.vincularIdentidadKeycloak(subject);
        cliente.sincronizarPerfil(nombre, apellido, email);
        return cliente;
    }

    private Cliente obtenerPerfilNoVinculado(
            String subject, String nombre, String apellido, String email, Jwt jwt) {
        if (Boolean.TRUE.equals(jwt.getClaim("email_verified"))) {
            return clienteRepository.findFirstByEmailAndKeycloakSubjectIsNullOrderByIdAsc(email)
                    .orElseGet(() -> new Cliente(nombre, apellido, email, subject));
        }
        return new Cliente(nombre, apellido, email, subject);
    }

    private String claimOpcional(Jwt jwt, String claimName, String fallback) {
        String value = jwt.getClaimAsString(claimName);
        return value == null || value.isBlank() ? fallback : value;
    }

    private String claimObligatorio(Jwt jwt, String claimName) {
        String value = jwt.getClaimAsString(claimName);
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El token no contiene el dato de perfil requerido: " + claimName
            );
        }
        return value;
    }
}
