package org.unrn.peliculas.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakGrantedAuthoritiesConverterTest {

    private final KeycloakGrantedAuthoritiesConverter converter = new KeycloakGrantedAuthoritiesConverter();

    @Test
    void returnsClientRolesAndIgnoresNonStringEntries() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none")
                .claim("resource_access", Map.of("almacen-frontend",
                        Map.of("roles", List.of("cart-permission-read", 12, "cart-permission-purchase"))))
                .build();

        assertThat(converter.convert(jwt)).extracting("authority")
                .containsExactly("cart-permission-read", "cart-permission-purchase");
    }

    @Test
    void returnsNoAuthoritiesForAbsentOrMalformedClientRoles() {
        Jwt absent = Jwt.withTokenValue("token").header("alg", "none").subject("subject").build();
        Jwt malformed = Jwt.withTokenValue("token").header("alg", "none")
                .claim("resource_access", Map.of("almacen-frontend", Map.of("roles", "not-a-list")))
                .build();

        assertThat(converter.convert(absent)).isEmpty();
        assertThat(converter.convert(malformed)).isEmpty();
    }
}
