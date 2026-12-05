package org.unrn.peliculas.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakGrantedAuthoritiesConverterTest {

    private final KeycloakGrantedAuthoritiesConverter converter =
            new KeycloakGrantedAuthoritiesConverter("ratings-client");

    @Test
    void convierteRolesValidosYUnicosDelCliente() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none")
                .claim("resource_access", Map.of("ratings-client",
                        Map.of("roles", List.of("rating-create", "", 4, "rating-create", "rating-read"))))
                .build();

        assertThat(converter.convert(jwt)).containsExactly(
                new SimpleGrantedAuthority("rating-create"),
                new SimpleGrantedAuthority("rating-read"));
    }

    @Test
    void devuelveVacioSiLaEstructuraDeAccesosNoTieneElFormatoEsperado() {
        Jwt absent = Jwt.withTokenValue("token").header("alg", "none")
                .claim("resource_access", Map.of("other-client", Map.of("roles", List.of("admin")))).build();
        Jwt rolesMissing = Jwt.withTokenValue("token").header("alg", "none")
                .claim("resource_access", Map.of("ratings-client", Map.of("roles", "invalid"))).build();
        Jwt accessMissing = Jwt.withTokenValue("token").header("alg", "none")
                .claim("resource_access", "invalid").build();

        assertThat(converter.convert(absent)).isEmpty();
        assertThat(converter.convert(rolesMissing)).isEmpty();
        assertThat(converter.convert(accessMissing)).isEmpty();
    }
}
