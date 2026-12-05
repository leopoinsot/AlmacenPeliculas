package org.unrn.peliculas.integration.compras;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class ComprasRestClientConfiguration {

    @Bean
    @Qualifier("comprasRestClient")
    RestClient comprasRestClient(
            @Value("${compras-service.base-url}") String baseUrl) {
        return RestClient.builder().baseUrl(baseUrl)
                .requestInterceptor(new org.unrn.peliculas.integration.catalogo.CatalogoBearerTokenInterceptor())
                .build();
    }
}
