package org.unrn.peliculas.integration.carrito;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.unrn.peliculas.integration.catalogo.CatalogoBearerTokenInterceptor;

@Configuration
public class CarritoRestClientConfiguration {

    @Bean
    @Qualifier("carritoRestClient")
    RestClient carritoRestClient(
            @Value("${carrito-service.base-url:http://localhost:8082}") String baseUrl) {
        return RestClient.builder()
                .requestInterceptor(new CatalogoBearerTokenInterceptor())
                .baseUrl(baseUrl)
                .build();
    }
}
