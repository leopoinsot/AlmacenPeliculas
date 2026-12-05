package org.unrn.peliculas.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import org.unrn.peliculas.model.entity.Carrito;
import org.unrn.peliculas.model.entity.CatalogoProjection;
import org.unrn.peliculas.repository.CarritoRepository;
import org.unrn.peliculas.repository.CatalogoProjectionRepository;
import org.unrn.peliculas.repository.ProcessedCatalogEventRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import({ProjectionEventProcessor.class, ProjectionEventProcessorTest.JacksonTestConfiguration.class})
class ProjectionEventProcessorTest {

    @TestConfiguration
    static class JacksonTestConfiguration {
        @Bean
        ObjectMapper objectMapper() {
            return JsonMapper.builder().build();
        }
    }

    @Autowired
    private ProjectionEventProcessor processor;
    @Autowired
    private CatalogoProjectionRepository projectionRepository;
    @Autowired
    private ProcessedCatalogEventRepository processedEventRepository;
    @Autowired
    private CarritoRepository carritoRepository;

    @Test
    void stockPuedeLlegarAntesQueLaPresentacionYNoSePierde() {
        Carrito carrito = new Carrito("sub-ana");
        carrito.agregarPelicula(pelicula(42L));
        carritoRepository.saveAndFlush(carrito);

        processor.procesar(evento("stock-1", "catalogo.stock.actualizado",
                "\"peliculaId\":42,\"stockDisponible\":6,\"stockVersion\":1,\"motivo\":\"ALTA_INICIAL\""));
        processor.procesar(evento("movie-1", "catalogo.pelicula.creada",
                "\"peliculaId\":42,\"titulo\":\"Ejemplo\",\"imagenChica\":\"imagen.jpg\","
                        + "\"activo\":true,\"precioCacheMinor\":250000,\"moneda\":\"ARS\",\"peliculaVersion\":1"));

        CatalogoProjection projection = projectionRepository.findById(42L).orElseThrow();
        assertThat(projection.peliculaVersion()).isEqualTo(1);
        assertThat(projection.stockVersion()).isEqualTo(1);
        assertThat(projection.stockDisponible()).isEqualTo(6);

        Carrito persistedCart = carritoRepository.findByOwnerSubject("sub-ana").orElseThrow();
        var snapshot = persistedCart.items().get(0).toDTO(null).pelicula();
        assertThat(snapshot.titulo()).isEqualTo("Ejemplo");
        assertThat(snapshot.precio()).isEqualTo(2500.0);
        assertThat(snapshot.stock()).isEqualTo(6);
    }

    @Test
    void versionesDePresentacionYStockSeComparanDeFormaIndependiente() {
        processor.procesar(evento("movie-2", "catalogo.pelicula.actualizada",
                "\"peliculaId\":42,\"titulo\":\"Nueva\",\"imagenChica\":\"nueva.jpg\","
                        + "\"activo\":true,\"precioCacheMinor\":300000,\"moneda\":\"ARS\",\"peliculaVersion\":2"));
        processor.procesar(evento("stock-3", "catalogo.stock.actualizado",
                "\"peliculaId\":42,\"stockDisponible\":3,\"stockVersion\":3,\"motivo\":\"AJUSTE_ADMINISTRATIVO\""));
        processor.procesar(evento("movie-1", "catalogo.pelicula.creada",
                "\"peliculaId\":42,\"titulo\":\"Antigua\",\"imagenChica\":\"vieja.jpg\","
                        + "\"activo\":true,\"precioCacheMinor\":100000,\"moneda\":\"ARS\",\"peliculaVersion\":1"));
        processor.procesar(evento("stock-2", "catalogo.stock.actualizado",
                "\"peliculaId\":42,\"stockDisponible\":9,\"stockVersion\":2,\"motivo\":\"AJUSTE_ADMINISTRATIVO\""));

        CatalogoProjection projection = projectionRepository.findById(42L).orElseThrow();
        assertThat(projection.peliculaVersion()).isEqualTo(2);
        assertThat(projection.stockVersion()).isEqualTo(3);
        assertThat(projection.titulo()).isEqualTo("Nueva");
        assertThat(projection.stockDisponible()).isEqualTo(3);
    }

    @Test
    void mismoEventIdSeAplicaUnaSolaVez() {
        byte[] event = evento("movie-1", "catalogo.pelicula.creada",
                "\"peliculaId\":42,\"titulo\":\"Ejemplo\",\"imagenChica\":\"imagen.jpg\","
                        + "\"activo\":true,\"precioCacheMinor\":250000,\"moneda\":\"ARS\",\"peliculaVersion\":1");
        processor.procesar(event);
        processor.procesar(event);

        assertThat(processedEventRepository.count()).isEqualTo(1);
        assertThat(projectionRepository.findById(42L).orElseThrow().peliculaVersion()).isEqualTo(1);
    }

    @Test
    void tipoDesconocidoEsErrorPermanente() {
        assertThatThrownBy(() -> processor.procesar(evento("other", "ratings.rating.creado",
                "\"peliculaId\":42,\"ratingId\":\"r1\"")))
                .isInstanceOf(PermanentProjectionEventException.class);
    }

    @Test
    void rechazaJsonEnvelopePayloadYCamposObligatoriosInvalidos() {
        assertThatThrownBy(() -> processor.procesar("not-json".getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                .isInstanceOf(PermanentProjectionEventException.class);
        assertThatThrownBy(() -> processor.procesar("{\"eventType\":\"catalogo.pelicula.creada\"}"
                .getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                .isInstanceOf(PermanentProjectionEventException.class);
        assertThatThrownBy(() -> processor.procesar(("{\"eventId\":\"bad-version\","
                + "\"eventType\":\"catalogo.pelicula.creada\",\"eventVersion\":2,"
                + "\"payload\":{\"peliculaId\":42}}").getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                .isInstanceOf(PermanentProjectionEventException.class);
        assertThatThrownBy(() -> processor.procesar(evento("bad-payload", "catalogo.pelicula.creada",
                "\"titulo\":\"no id\"")))
                .isInstanceOf(PermanentProjectionEventException.class);
        assertThatThrownBy(() -> processor.procesar(evento("bad-version", "catalogo.pelicula.creada",
                "\"peliculaId\":42,\"peliculaVersion\":0")))
                .isInstanceOf(PermanentProjectionEventException.class);
    }

    @Test
    void aplicaEliminacionYRechazaStockInvalido() {
        processor.procesar(evento("created", "catalogo.pelicula.creada",
                "\"peliculaId\":42,\"titulo\":\"Film\",\"activo\":true,\"peliculaVersion\":1"));
        processor.procesar(evento("deleted", "catalogo.pelicula.eliminada",
                "\"peliculaId\":42,\"peliculaVersion\":2"));

        CatalogoProjection projection = projectionRepository.findById(42L).orElseThrow();
        assertThat(projection.activo()).isFalse();
        assertThat(projection.peliculaVersion()).isEqualTo(2);
        assertThatThrownBy(() -> processor.procesar(evento("bad-stock", "catalogo.stock.actualizado",
                "\"peliculaId\":42,\"stockDisponible\":3,\"stockVersion\":0")))
                .isInstanceOf(PermanentProjectionEventException.class);
    }

    private static byte[] evento(String id, String type, String payload) {
        String json = "{\"eventId\":\"" + id + "\",\"eventType\":\"" + type
                + "\",\"eventVersion\":1,\"occurredAt\":\"2026-12-02T00:00:00Z\","
                + "\"aggregateId\":\"42\",\"correlationId\":null,\"causationId\":null,"
                + "\"payload\":{" + payload + "}}";
        return json.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private static org.unrn.peliculas.integration.catalogo.PeliculaCatalogoDTO pelicula(Long id) {
        return new org.unrn.peliculas.integration.catalogo.PeliculaCatalogoDTO(
                id, "Snapshot", null, List.of(), List.of(), "DVD", "Accion", "Sinopsis",
                "Nuevo", "chica.jpg", "grande.jpg", 99.0, 99.0, 12);
    }
}
