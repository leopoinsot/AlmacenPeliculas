package org.unrn.peliculas.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakGrantedAuthoritiesConverterTest {

    private final KeycloakGrantedAuthoritiesConverter converter =
            new KeycloakGrantedAuthoritiesConverter("almacen-frontend");

    @Test
    void convert_leeRolesDeTodosLosClientesConfiguradoYAdicionales() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("resource_access", Map.of(
                        "almacen-frontend", Map.of("roles", List.of("carrito:cliente")),
                        "otro-cliente", Map.of("roles", List.of("catalogo:admin"))
                ))
                .build();

        assertThat(nombres(converter.convert(jwt))).contains(
                "carrito:cliente",
                "catalogo:admin",
                "ROLE_catalogo:admin",
                "movie-permission-create",
                "movie-permission-delete");
    }

    @Test
    void convert_sinResourceAccessDevuelveListaVacia() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("sub", "user")
                .build();
        assertThat(converter.convert(jwt)).isEmpty();
    }

    @Test
    void convert_sinRolesDelClienteDevuelveListaVacia() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("resource_access", Map.of())
                .build();

        assertThat(converter.convert(jwt)).isEmpty();
    }

    @Test
    void convert_aceptaVariosPermisosYEliminaDuplicados() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("resource_access", Map.of(
                        "almacen-frontend", Map.of("roles", List.of(
                                "movie-permission-read",
                                "movie-permission-create",
                                "movie-permission-read"
                        ))
                ))
                .build();

        assertThat(nombres(converter.convert(jwt)))
                .containsExactly("movie-permission-read", "movie-permission-create");
    }

    @Test
    void convert_expandeRolCompuestoDeAdministracionDeCatalogo() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("resource_access", Map.of(
                        "almacen-frontend", Map.of("roles", List.of("catalogo:admin"))
                ))
                .build();

        assertThat(nombres(converter.convert(jwt))).containsExactly(
                "catalogo:admin",
                "ROLE_catalogo:admin",
                "movie-permission-read",
                "movie-permission-create",
                "movie-permission-update",
                "movie-permission-delete"
        );
    }

    @Test
    void convert_mapeaTokenRealConRolesSoloEnResourceAccessDelFrontend() {
        Jwt jwt = Jwt.withTokenValue("eyJhbGciOiJSUzI1NiJ9.real-admin-token")
                .header("alg", "RS256")
                .claim("resource_access", Map.of(
                        "almacen-frontend", Map.of("roles", List.of(
                                "catalogo:admin",
                                "movie-permission-create",
                                "movie-permission-delete"))))
                .claim("realm_access", Map.of("roles", List.of("default-roles-almacen-peliculas")))
                .build();

        assertThat(nombres(converter.convert(jwt))).contains(
                "movie-permission-create",
                "movie-permission-delete",
                "ROLE_catalogo:admin");
    }

    @Test
    void convert_mapeaGrupoAdministradorYRolDeRealm() {
        Jwt group = Jwt.withTokenValue("token").header("alg", "none")
                .claim("groups", List.of("administradores"))
                .build();
        Jwt realmRole = Jwt.withTokenValue("token").header("alg", "none")
                .claim("realm_access", Map.of("roles", List.of("administradores")))
                .build();

        assertThat(nombres(converter.convert(group))).containsExactly("ROLE_administradores");
        assertThat(nombres(converter.convert(realmRole)))
                .containsExactly("administradores", "ROLE_administradores");
    }

    @Test
    void convert_ignoraClaimsMalFormadosYElementosNoString() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("resource_access", Map.of(
                        "almacen-frontend", Map.of("roles", Arrays.asList(
                                "cart-permission-read", 12, null
                        ))
                ))
                .build();

        assertThat(nombres(converter.convert(jwt))).containsExactly("cart-permission-read");
    }

    @Test
    void convert_ignoraResourceAccessYRolesConTiposIncorrectos() {
        Jwt resourceAccessInvalido = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("resource_access", List.of("not-a-map"))
                .build();
        Jwt rolesInvalidos = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("resource_access", Map.of(
                        "almacen-frontend", Map.of("roles", "not-a-list")
                ))
                .build();
        Jwt clientInvalid = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("resource_access", Map.of(
                        "almacen-frontend", List.of("not-a-map")
                ))
                .build();

        assertThat(converter.convert(resourceAccessInvalido)).isEmpty();
        assertThat(converter.convert(rolesInvalidos)).isEmpty();
        assertThat(converter.convert(clientInvalid)).isEmpty();
    }

    private static List<String> nombres(Iterable<org.springframework.security.core.GrantedAuthority> authorities) {
        List<String> names = new ArrayList<>();
        authorities.forEach(authority -> names.add(authority.getAuthority()));
        return names;
    }
}
