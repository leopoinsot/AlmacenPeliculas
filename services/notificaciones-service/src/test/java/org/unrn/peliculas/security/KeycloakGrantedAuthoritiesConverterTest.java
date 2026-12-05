package org.unrn.peliculas.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakGrantedAuthoritiesConverterTest {

    private final KeycloakGrantedAuthoritiesConverter converter =
            new KeycloakGrantedAuthoritiesConverter("notificaciones-client");

    @Test
    void convierteSoloRolesValidosDelClienteConfigurado() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none")
                .claim("resource_access", Map.of("notificaciones-client",
                        Map.of("roles", List.of("notification-read", "", 7, "notification-admin"))))
                .build();

        assertThat(converter.convert(jwt)).containsExactly(
                new SimpleGrantedAuthority("notification-read"),
                new SimpleGrantedAuthority("notification-admin"));
    }

    @Test
    void devuelveColeccionVaciaAnteClaimsAusentesOInvalidos() {
        Jwt absent = Jwt.withTokenValue("token").header("alg", "none")
                .claim("resource_access", Map.of("other-client", Map.of("roles", List.of("admin")))).build();
        Jwt wrongClient = Jwt.withTokenValue("token").header("alg", "none")
                .claim("resource_access", Map.of("notificaciones-client", "not-a-map")).build();
        Jwt wrongClaim = Jwt.withTokenValue("token").header("alg", "none")
                .claim("resource_access", "not-a-map").build();

        assertThat(converter.convert(absent)).isEmpty();
        assertThat(converter.convert(wrongClient)).isEmpty();
        assertThat(converter.convert(wrongClaim)).isEmpty();
    }
}
