package org.unrn.peliculas.security;

import org.springframework.beans.factory.annotation.Value;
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

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

    @Bean
    SecurityFilterChain descuentosSecurityFilterChain(
            HttpSecurity http,
            KeycloakGrantedAuthoritiesConverter authoritiesConverter) throws Exception {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);

        return http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/descuentos/publicados").permitAll()
                        .requestMatchers(HttpMethod.GET, "/descuentos/vigentes").authenticated()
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
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
                .build();
    }

    @Bean
    CorsConfigurationSource descuentosCorsConfigurationSource(
            @Value("${app.security.cors.allowed-origin}") String allowedOrigin) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(allowedOrigin));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
