package org.unrn.peliculas.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class KeycloakGrantedAuthoritiesConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    private final String clientId;

    public KeycloakGrantedAuthoritiesConverter(
            @Value("${app.security.keycloak.client-id}") String clientId) {
        this.clientId = clientId;
    }

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();

        addAuthorities(authorities, jwt.getClaims().get("groups"));
        addRoleAuthorities(authorities, jwt.getClaims().get("realm_access"));

        Object resourceAccessClaim = jwt.getClaims().get("resource_access");
        if (resourceAccessClaim instanceof Map<?, ?> resourceAccess) {
            addRoleAuthorities(authorities, resourceAccess.get(clientId));
            resourceAccess.forEach((id, clientAccess) -> {
                if (!clientId.equals(id)) {
                    addRoleAuthorities(authorities, clientAccess);
                }
            });
        }
        return List.copyOf(authorities);
    }

    private static void addRoleAuthorities(Set<GrantedAuthority> authorities, Object accessClaim) {
        if (!(accessClaim instanceof Map<?, ?> access)
                || !(access.get("roles") instanceof Collection<?> roles)) {
            return;
        }
        for (Object role : roles) {
            if (role instanceof String name && !name.isBlank()) {
                authorities.add(new SimpleGrantedAuthority(name));
                if ("catalogo:admin".equals(name)) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_catalogo:admin"));
                    authorities.add(new SimpleGrantedAuthority("movie-permission-read"));
                    authorities.add(new SimpleGrantedAuthority("movie-permission-create"));
                    authorities.add(new SimpleGrantedAuthority("movie-permission-update"));
                    authorities.add(new SimpleGrantedAuthority("movie-permission-delete"));
                } else if ("administradores".equals(name)) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_administradores"));
                }
            }
        }
    }

    private static void addAuthorities(Set<GrantedAuthority> authorities, Object groupsClaim) {
        if (!(groupsClaim instanceof Collection<?> groups)) {
            return;
        }
        for (Object group : groups) {
            if (group instanceof String name
                    && ("/administradores".equals(name) || "administradores".equals(name))) {
                authorities.add(new SimpleGrantedAuthority("ROLE_administradores"));
            }
        }
    }
}
