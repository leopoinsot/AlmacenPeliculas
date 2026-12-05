package org.unrn.peliculas;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;
import org.unrn.AlmacenDePeliculas;

import static org.mockito.Mockito.mockStatic;

class LauncherTest {

    @Test
    void mainDelLauncherPrincipalIniciaLaAplicacion() {
        String[] args = {"--spring.main.web-application-type=none"};
        try (MockedStatic<SpringApplication> springApplication = mockStatic(SpringApplication.class)) {
            AlmacenDePeliculas.main(args);

            springApplication.verify(() -> SpringApplication.run(AlmacenDePeliculas.class, args));
        }
    }

    @Test
    void mainDelLauncherSecundarioIniciaLaAplicacion() {
        String[] args = {"--spring.main.web-application-type=none"};
        try (MockedStatic<SpringApplication> springApplication = mockStatic(SpringApplication.class)) {
            MainPeliculas.main(args);

            springApplication.verify(() -> SpringApplication.run(AlmacenDePeliculas.class, args));
        }
    }
}
