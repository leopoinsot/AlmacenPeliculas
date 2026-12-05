package org.unrn.peliculas.integration.backend;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class BackendRestClientConfiguration {

    @Bean
    @Qualifier("usuariosRestClient")
    RestClient usuariosRestClient(
            @Value("${usuarios-service.base-url}") String baseUrl) {
        return RestClient.builder().baseUrl(baseUrl).build();
    }

    @Bean
    @Qualifier("descuentosRestClient")
    RestClient descuentosRestClient(
            @Value("${descuentos-service.base-url}") String baseUrl) {
        return RestClient.builder().baseUrl(baseUrl).build();
    }

    @Bean
    @Qualifier("ratingsRestClient")
    RestClient ratingsRestClient(
            @Value("${ratings-service.base-url}") String baseUrl) {
        return RestClient.builder().baseUrl(baseUrl).build();
    }
}
