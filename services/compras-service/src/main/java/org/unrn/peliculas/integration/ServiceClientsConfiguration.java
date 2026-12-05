package org.unrn.peliculas.integration;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class ServiceClientsConfiguration {

    @Bean
    CurrentBearerTokenInterceptor currentBearerTokenInterceptor() {
        return new CurrentBearerTokenInterceptor();
    }

    @Bean
    @Qualifier("catalogoRestClient")
    RestClient catalogoRestClient(
            CurrentBearerTokenInterceptor interceptor,
            @Value("${catalogo-service.base-url}") String baseUrl) {
        return RestClient.builder().baseUrl(baseUrl).requestInterceptor(interceptor).build();
    }

    @Bean
    @Qualifier("carritoRestClient")
    RestClient carritoRestClient(
            CurrentBearerTokenInterceptor interceptor,
            @Value("${carrito-service.base-url}") String baseUrl) {
        return RestClient.builder().baseUrl(baseUrl).requestInterceptor(interceptor).build();
    }

    @Bean
    @Qualifier("descuentosRestClient")
    RestClient descuentosRestClient(
            CurrentBearerTokenInterceptor interceptor,
            @Value("${descuentos-service.base-url}") String baseUrl) {
        return RestClient.builder().baseUrl(baseUrl).requestInterceptor(interceptor).build();
    }
}
