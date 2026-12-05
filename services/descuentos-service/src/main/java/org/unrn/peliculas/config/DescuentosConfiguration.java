package org.unrn.peliculas.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class DescuentosConfiguration {

    @Bean
    Clock descuentosClock() {
        return Clock.systemDefaultZone();
    }
}
