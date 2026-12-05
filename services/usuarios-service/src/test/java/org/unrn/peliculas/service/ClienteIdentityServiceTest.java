package org.unrn.peliculas.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.unrn.peliculas.model.entity.Cliente;
import org.unrn.peliculas.repository.ClienteRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import(ClienteIdentityService.class)
class ClienteIdentityServiceTest {

    @Autowired
    private ClienteIdentityService clienteIdentityService;

    @Autowired
    private ClienteRepository clienteRepository;

    @Test
    void creaPerfilVinculadoAlSubjectYLoSincronizaEnSolicitudesPosteriores() {
        var first = clienteIdentityService.obtenerPerfil(jwt("subject-1", "Ana", "Lopez", "ana@example.test", true));
        var updated = clienteIdentityService.obtenerPerfil(
                jwt("subject-1", "Ana Maria", "Lopez", "ana.maria@example.test", true));

        assertThat(first.idCliente()).isNotNull();
        assertThat(updated.idCliente()).isEqualTo(first.idCliente());
        assertThat(updated.nombre()).isEqualTo("Ana Maria");
        assertThat(updated.email()).isEqualTo("ana.maria@example.test");
        assertThat(clienteRepository.findAll()).hasSize(1);
        assertThat(clienteRepository.findByKeycloakSubject("subject-1"))
                .get()
                .extracting(Cliente::keycloakSubject)
                .isEqualTo("subject-1");
    }

    @Test
    void reutilizaPerfilSinVincularSoloCuandoElEmailDelTokenEstaVerificado() {
        Cliente legacyProfile = clienteRepository.saveAndFlush(
                new Cliente("Ana", "Lopez", "ana@example.test"));

        var resolved = clienteIdentityService.obtenerPerfil(jwt(
                "subject-2", "Ana Actualizada", "Lopez", "ana@example.test", true));

        assertThat(resolved.idCliente()).isEqualTo(legacyProfile.id());
        assertThat(resolved.nombre()).isEqualTo("Ana Actualizada");
        assertThat(clienteRepository.findAll()).hasSize(1);
    }

    @Test
    void noVinculaUnPerfilExistentePorEmailSiElTokenNoVerificaEseEmail() {
        clienteRepository.saveAndFlush(new Cliente("Ana", "Lopez", "ana@example.test"));

        var resolved = clienteIdentityService.obtenerPerfil(jwt(
                "subject-3", "Ana", "Lopez", "ana@example.test", false));

        assertThat(clienteRepository.findAll()).hasSize(2);
        assertThat(clienteRepository.findByKeycloakSubject("subject-3")).isPresent();
        assertThat(resolved.email()).isEqualTo("ana@example.test");
    }

    @Test
    void conservaLosDatosExistentesCuandoElJwtNoIncluyeClaimsDePerfilOEmailNoVerificado() {
        clienteIdentityService.obtenerPerfil(jwt("subject-4", "Ana", "Lopez", "ana@example.test", true));
        Jwt partialToken = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("subject-4")
                .claim("email", "unverified@example.test")
                .claim("email_verified", false)
                .build();

        var resolved = clienteIdentityService.obtenerPerfil(partialToken);

        assertThat(resolved.nombre()).isEqualTo("Ana");
        assertThat(resolved.apellido()).isEqualTo("Lopez");
        assertThat(resolved.email()).isEqualTo("ana@example.test");
    }

    @Test
    void noPermiteCambiarElSubjectUnaVezVinculado() {
        Cliente cliente = new Cliente("Ana", "Lopez", "ana@example.test", "subject-1");

        assertThatThrownBy(() -> cliente.vincularIdentidadKeycloak("subject-2"))
                .isInstanceOf(IllegalStateException.class);
        assertThat(cliente.keycloakSubject()).isEqualTo("subject-1");
    }

    private Jwt jwt(String subject, String name, String familyName, String email, boolean emailVerified) {
        return Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject(subject)
                .claim("given_name", name)
                .claim("family_name", familyName)
                .claim("email", email)
                .claim("email_verified", emailVerified)
                .build();
    }
}
