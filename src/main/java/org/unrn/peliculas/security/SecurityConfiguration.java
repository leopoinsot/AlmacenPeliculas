package org.unrn.peliculas.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.net.URI;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            Environment environment,
            KeycloakGrantedAuthoritiesConverter authoritiesConverter) throws Exception {
        validarConfiguracionProduccion(environment);
        JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);

        return http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/peliculas/actores", "/peliculas/directores").permitAll()
                        .requestMatchers(HttpMethod.GET, "/peliculas", "/peliculas/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/peliculas/stock/descontar")
                        .hasAuthority("cart-permission-purchase")
                        .requestMatchers(HttpMethod.POST, "/peliculas", "/peliculas/actores", "/peliculas/directores")
                        .hasAuthority("movie-permission-create")
                        .requestMatchers(HttpMethod.PUT, "/peliculas/**")
                        .hasAuthority("movie-permission-update")
                        .requestMatchers(HttpMethod.DELETE, "/peliculas/**")
                        .hasAuthority("movie-permission-delete")
                        .requestMatchers(HttpMethod.GET, "/carrito/checkout")
                        .hasAuthority("cart-permission-purchase")
                        .requestMatchers(HttpMethod.GET, "/carrito", "/carrito/**")
                        .hasAuthority("cart-permission-read")
                        .requestMatchers(HttpMethod.POST, "/carrito/agregar/**")
                        .hasAuthority("cart-permission-add")
                        .requestMatchers(HttpMethod.POST, "/carrito/comprar")
                        .hasAuthority("cart-permission-purchase")
                        .requestMatchers(HttpMethod.DELETE, "/carrito/checkout")
                        .hasAuthority("cart-permission-purchase")
                        .requestMatchers(HttpMethod.DELETE, "/carrito/items/**")
                        .hasAuthority("cart-permission-delete")
                        .requestMatchers(HttpMethod.POST, "/compras")
                        .hasAuthority("cart-permission-purchase")
                        .requestMatchers(HttpMethod.GET, "/compras", "/compras/**")
                        .authenticated()
                        .requestMatchers(HttpMethod.GET, "/usuarios/**")
                        .authenticated()
                        .requestMatchers(HttpMethod.GET, "/descuentos/publicados")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/descuentos/vigentes")
                        .authenticated()
                        .requestMatchers(HttpMethod.GET, "/descuentos")
                        .hasAnyAuthority("movie-permission-delete", "movie-permission-create",
                                "ROLE_catalogo:admin", "ROLE_administradores")
                        .requestMatchers(HttpMethod.POST, "/descuentos")
                        .hasAnyAuthority("movie-permission-delete", "movie-permission-create",
                                "ROLE_catalogo:admin", "ROLE_administradores")
                        .requestMatchers(HttpMethod.PUT, "/descuentos/**")
                        .hasAnyAuthority("movie-permission-delete", "movie-permission-create",
                                "ROLE_catalogo:admin", "ROLE_administradores")
                        .requestMatchers(HttpMethod.PATCH, "/descuentos/**")
                        .hasAnyAuthority("movie-permission-delete", "movie-permission-create",
                                "ROLE_catalogo:admin", "ROLE_administradores")
                        .requestMatchers(HttpMethod.POST, "/descuentos/**")
                        .hasAnyAuthority("movie-permission-delete", "movie-permission-create",
                                "ROLE_catalogo:admin", "ROLE_administradores")
                        .requestMatchers(HttpMethod.DELETE, "/descuentos/**")
                        .hasAnyAuthority("movie-permission-delete", "movie-permission-create",
                                "ROLE_catalogo:admin", "ROLE_administradores")
                        .requestMatchers("/ratings/**")
                        .authenticated()
                        .requestMatchers(
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs/**"
                        ).permitAll()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)))
                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${app.security.cors.allowed-origin}") String allowedOrigin) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(allowedOrigin));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "Idempotency-Key"));
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    private static void validarConfiguracionProduccion(Environment environment) {
        if (!environment.matchesProfiles("prod")) {
            return;
        }

        URI issuer = URI.create(environment.getRequiredProperty(
                "spring.security.oauth2.resourceserver.jwt.issuer-uri"));
        URI jwkSet = URI.create(environment.getRequiredProperty(
                "spring.security.oauth2.resourceserver.jwt.jwk-set-uri"));
        URI frontend = URI.create(environment.getRequiredProperty("app.security.cors.allowed-origin"));

        if (!"https".equalsIgnoreCase(issuer.getScheme())
                || !"https".equalsIgnoreCase(jwkSet.getScheme())
                || !"https".equalsIgnoreCase(frontend.getScheme())) {
            throw new IllegalStateException("El perfil prod requiere HTTPS para Keycloak, JWKS y el frontend.");
        }
        if (!jwkSet.getPath().equals(issuer.getPath() + "/protocol/openid-connect/certs")) {
            throw new IllegalStateException("El issuer y la URL JWKS deben apuntar al mismo realm de Keycloak.");
        }
        if (frontend.getHost() == null || frontend.getPath().length() > 1
                || frontend.getQuery() != null || frontend.getFragment() != null) {
            throw new IllegalStateException("FRONTEND_ORIGIN debe ser un origen HTTPS, sin ruta ni parámetros.");
        }
    }
}
