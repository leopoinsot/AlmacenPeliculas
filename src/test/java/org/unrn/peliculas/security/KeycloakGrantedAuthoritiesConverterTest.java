package org.unrn.peliculas.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KeycloakGrantedAuthoritiesConverterTest {

    private final KeycloakGrantedAuthoritiesConverter converter =
            new KeycloakGrantedAuthoritiesConverter("almacen-frontend");

    @Test
    void convert_leeSoloRolesDelClienteConfigurado() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("resource_access", Map.of(
                        "almacen-frontend", Map.of("roles", List.of("carrito:cliente")),
                        "otro-cliente", Map.of("roles", List.of("catalogo:admin"))
                ))
                .build();

        assertEquals(
                List.of("carrito:cliente"),
                converter.convert(jwt).stream()
                        .map(authority -> authority.getAuthority())
                        .toList()
        );
    }

    @Test
    void convert_sinRolesDelClienteDevuelveListaVacia() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("resource_access", Map.of())
                .build();

        assertEquals(List.of(), converter.convert(jwt));
    }
}
