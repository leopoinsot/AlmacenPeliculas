package org.unrn.peliculas.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakGrantedAuthoritiesConverterTest {

    private final KeycloakGrantedAuthoritiesConverter converter =
            new KeycloakGrantedAuthoritiesConverter("almacen-frontend");

    @Test
    void extraeLosRolesDelClienteConfiguradoYEliminaDuplicados() {
        Jwt jwt = token(Map.of(
                "almacen-frontend", Map.of("roles", List.of(
                        "movie-permission-read", "movie-permission-create", "movie-permission-read")),
                "otro-cliente", Map.of("roles", List.of("admin"))));

        assertThat(authorities(converter.convert(jwt)))
                .containsExactly("movie-permission-read", "movie-permission-create", "admin");
    }

    @Test
    void expandeElRolCompuestoDeAdministracionDeCatalogo() {
        Jwt jwt = token(Map.of(
                "almacen-frontend", Map.of("roles", List.of("catalogo:admin"))));

        assertThat(authorities(converter.convert(jwt))).containsExactly(
                "catalogo:admin",
                "ROLE_catalogo:admin",
                "movie-permission-read",
                "movie-permission-create",
                "movie-permission-update",
                "movie-permission-delete");
    }

    @Test
    void extraeAuthoritiesDeTokenRealConRolesSoloEnResourceAccessDelFrontend() {
        Jwt jwt = Jwt.withTokenValue("eyJhbGciOiJSUzI1NiJ9.real-admin-token")
                .header("alg", "RS256")
                .claim("resource_access", Map.of(
                        "almacen-frontend", Map.of("roles", List.of(
                                "catalogo:admin",
                                "movie-permission-create",
                                "movie-permission-delete"))))
                .claim("realm_access", Map.of("roles", List.of("default-roles-almacen-peliculas")))
                .build();

        assertThat(authorities(converter.convert(jwt))).contains(
                "movie-permission-create",
                "movie-permission-delete",
                "ROLE_catalogo:admin");
    }

    @Test
    void extraeRolesDeTodosLosClientesResourceAccess() {
        Jwt jwt = token(Map.of(
                "almacen-frontend", Map.of("roles", List.of("movie-permission-create")),
                "other-client", Map.of("roles", List.of("movie-permission-delete"))));

        assertThat(authorities(converter.convert(jwt)))
                .contains("movie-permission-create", "movie-permission-delete");
    }

    @Test
    void mapeaGruposYRolesDeRealmComoAuthoritiesAdministrativas() {
        Jwt groupJwt = Jwt.withTokenValue("token").header("alg", "none")
                .claim("groups", List.of("/administradores"))
                .build();
        Jwt realmRoleJwt = Jwt.withTokenValue("token").header("alg", "none")
                .claim("realm_access", Map.of("roles", List.of("administradores")))
                .build();

        assertThat(authorities(converter.convert(groupJwt))).containsExactly("ROLE_administradores");
        assertThat(authorities(converter.convert(realmRoleJwt)))
                .containsExactly("administradores", "ROLE_administradores");
    }

    @Test
    void devuelveVacioSiResourceAccessNoEsUnMapa() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("resource_access", List.of("invalid"))
                .build();

        assertThat(converter.convert(jwt)).isEmpty();
    }

    @Test
    void devuelveVacioSiFaltaElClienteOLosRolesNoSonUnaColeccion() {
        Jwt clienteAusente = token(Map.of());
        Jwt clienteInvalido = token(Map.of("almacen-frontend", List.of("invalid")));
        Jwt rolesAusentes = token(Map.of("almacen-frontend", Map.of()));
        Jwt rolesInvalidos = token(Map.of("almacen-frontend", Map.of("roles", "invalid")));

        assertThat(converter.convert(clienteAusente)).isEmpty();
        assertThat(converter.convert(clienteInvalido)).isEmpty();
        assertThat(converter.convert(rolesAusentes)).isEmpty();
        assertThat(converter.convert(rolesInvalidos)).isEmpty();
    }

    @Test
    void ignoraRolesQueNoSeanCadenasONoTenganContenido() {
        Jwt jwt = token(Map.of("almacen-frontend", Map.of(
                "roles", Arrays.asList("movie-permission-read", 12, "", "   ", null))));

        assertThat(authorities(converter.convert(jwt)))
                .containsExactly("movie-permission-read");
    }

    private static Jwt token(Map<String, ?> resourceAccess) {
        return Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("resource_access", resourceAccess)
                .build();
    }

    private static List<String> authorities(Collection<GrantedAuthority> authorities) {
        List<String> names = new ArrayList<>();
        authorities.forEach(authority -> names.add(authority.getAuthority()));
        return names;
    }
}
