package org.unrn.peliculas.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakGrantedAuthoritiesConverterTest {

    private final KeycloakGrantedAuthoritiesConverter converter =
            new KeycloakGrantedAuthoritiesConverter("carrito-client");

    @Test
    void convierteRolesValidosDelClienteConfiguradoSinDuplicados() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none")
                .claim("resource_access", Map.of("carrito-client",
                        Map.of("roles", List.of("cart-read", "", 4, "cart-read", "cart-add"))))
                .build();

        assertThat(converter.convert(jwt)).containsExactly(
                new SimpleGrantedAuthority("cart-read"),
                new SimpleGrantedAuthority("cart-add"));
    }

    @Test
    void devuelveVacioParaClaimsIncompletosOConTiposIncorrectos() {
        Jwt absent = Jwt.withTokenValue("token").header("alg", "none")
                .claim("resource_access", Map.of("other-client", Map.of("roles", List.of("admin")))).build();
        Jwt noRoles = Jwt.withTokenValue("token").header("alg", "none")
                .claim("resource_access", Map.of("carrito-client", Map.of("roles", "not-a-list"))).build();
        Jwt wrongClaim = Jwt.withTokenValue("token").header("alg", "none")
                .claim("resource_access", "not-a-map").build();

        assertThat(converter.convert(absent)).isEmpty();
        assertThat(converter.convert(noRoles)).isEmpty();
        assertThat(converter.convert(wrongClaim)).isEmpty();
    }
}
