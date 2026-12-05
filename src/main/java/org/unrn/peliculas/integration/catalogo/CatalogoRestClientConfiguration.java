package org.unrn.peliculas.integration.catalogo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class CatalogoRestClientConfiguration {

    @Bean
    @Qualifier("catalogoRestClient")
    RestClient catalogoRestClient(
            @Value("${catalogo-service.base-url:http://localhost:8081}") String baseUrl) {
        return RestClient.builder()
                .requestInterceptor(new CatalogoBearerTokenInterceptor())
                .baseUrl(baseUrl)
                .build();
    }
}
