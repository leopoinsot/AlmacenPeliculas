package org.unrn.peliculas.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.unrn.peliculas.model.entity.Cliente;
import org.unrn.peliculas.repository.ClienteRepository;

@Service
public class ClienteIdentityService {

    private final ClienteRepository clienteRepository;

    public ClienteIdentityService(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    @Transactional
    public Long obtenerIdCliente(Jwt jwt) {
        String subject = claimObligatorio(jwt, "sub");
        var clienteExistente = clienteRepository.findByKeycloakSubject(subject);
        if (clienteExistente.isPresent()) {
            return clienteExistente.get().id();
        }

        String email = claimObligatorio(jwt, "email");
        Cliente cliente = Boolean.TRUE.equals(jwt.getClaim("email_verified"))
                ? clienteRepository.findByEmailAndKeycloakSubjectIsNull(email).orElse(null)
                : null;

        if (cliente == null) {
            cliente = new Cliente(
                    claimObligatorio(jwt, "given_name"),
                    claimObligatorio(jwt, "family_name"),
                    email
            );
        }
        cliente.vincularIdentidadKeycloak(subject);
        return clienteRepository.save(cliente).id();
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
