package org.unrn.peliculas.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import org.unrn.peliculas.model.entity.CatalogoOutboxEvent;
import org.unrn.peliculas.model.entity.CatalogoSequence;
import org.unrn.peliculas.model.entity.Pelicula;
import org.unrn.peliculas.model.event.CatalogoEventEnvelope;
import org.unrn.peliculas.model.event.PeliculaActualizadaPayload;
import org.unrn.peliculas.model.event.PeliculaCreadaPayload;
import org.unrn.peliculas.model.event.PeliculaEliminadaPayload;
import org.unrn.peliculas.model.event.StockActualizadoPayload;
import org.unrn.peliculas.repository.CatalogoOutboxRepository;
import org.unrn.peliculas.repository.CatalogoSequenceRepository;

import java.time.Instant;
import java.util.UUID;

@Service
public class CatalogoEventService {

    public static final String PELICULA_CREADA = "catalogo.pelicula.creada";
    public static final String PELICULA_ACTUALIZADA = "catalogo.pelicula.actualizada";
    public static final String PELICULA_ELIMINADA = "catalogo.pelicula.eliminada";
    public static final String STOCK_ACTUALIZADO = "catalogo.stock.actualizado";

    private final CatalogoSequenceRepository sequenceRepository;
    private final CatalogoOutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final String currency;

    public CatalogoEventService(
            CatalogoSequenceRepository sequenceRepository,
            CatalogoOutboxRepository outboxRepository,
            ObjectMapper objectMapper,
            @Value("${app.events.currency:ARS}") String currency) {
        this.sequenceRepository = sequenceRepository;
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
        this.currency = currency;
    }

    @Transactional
    public void registrarCreacion(Pelicula pelicula) {
        CatalogoSequence sequence = obtenerSecuencia(pelicula.toDTO().idPelicula());
        long peliculaVersion = sequence.incrementarPeliculaVersion();
        long stockVersion = sequence.incrementarStockVersion();
        registrar(PELICULA_CREADA, pelicula.toDTO().idPelicula(), peliculaVersion,
                new PeliculaCreadaPayload(pelicula.toDTO().idPelicula(), pelicula.toDTO().titulo(),
                        pelicula.toDTO().imagenChica(), true, aMinor(pelicula.precio()), currency, peliculaVersion));
        registrar(STOCK_ACTUALIZADO, pelicula.toDTO().idPelicula(), stockVersion,
                new StockActualizadoPayload(pelicula.toDTO().idPelicula(), pelicula.stock(), stockVersion, "ALTA_INICIAL"));
    }

    @Transactional
    public void registrarActualizacion(Pelicula pelicula, boolean stockCambio) {
        CatalogoSequence sequence = obtenerSecuencia(pelicula.toDTO().idPelicula());
        long peliculaVersion = sequence.incrementarPeliculaVersion();
        registrar(PELICULA_ACTUALIZADA, pelicula.toDTO().idPelicula(), peliculaVersion,
                new PeliculaActualizadaPayload(pelicula.toDTO().idPelicula(), pelicula.toDTO().titulo(),
                        pelicula.toDTO().imagenChica(), true, aMinor(pelicula.precio()), currency, peliculaVersion));
        if (stockCambio) {
            registrarStock(pelicula, sequence, "AJUSTE_ADMINISTRATIVO");
        }
    }

    @Transactional
    public void registrarEliminacion(Long peliculaId) {
        CatalogoSequence sequence = obtenerSecuencia(peliculaId);
        long peliculaVersion = sequence.incrementarPeliculaVersion();
        registrar(PELICULA_ELIMINADA, peliculaId, peliculaVersion,
                new PeliculaEliminadaPayload(peliculaId, peliculaVersion));
    }

    @Transactional
    public void registrarStock(Pelicula pelicula, String motivo) {
        CatalogoSequence sequence = obtenerSecuencia(pelicula.toDTO().idPelicula());
        registrarStock(pelicula, sequence, motivo);
    }

    private void registrarStock(Pelicula pelicula, CatalogoSequence sequence, String motivo) {
        long stockVersion = sequence.incrementarStockVersion();
        registrar(STOCK_ACTUALIZADO, pelicula.toDTO().idPelicula(), stockVersion,
                new StockActualizadoPayload(pelicula.toDTO().idPelicula(), pelicula.stock(), stockVersion, motivo));
    }

    private CatalogoSequence obtenerSecuencia(Long peliculaId) {
        return sequenceRepository.findLockedByPeliculaId(peliculaId)
                .orElseGet(() -> sequenceRepository.saveAndFlush(new CatalogoSequence(peliculaId)));
    }

    private void registrar(String eventType, Long peliculaId, long sequence, Object payload) {
        String eventId = UUID.randomUUID().toString();
        var envelope = new CatalogoEventEnvelope<>(
                eventId, eventType, 1, Instant.now(), peliculaId.toString(), null, null, payload);
        try {
            outboxRepository.save(new CatalogoOutboxEvent(
                    eventId, eventType, peliculaId.toString(), sequence,
                    objectMapper.writeValueAsString(envelope)));
        } catch (JacksonException exception) {
            throw new IllegalStateException("No se pudo serializar el evento " + eventType, exception);
        }
    }

    private static long aMinor(Double price) {
        return Math.round(price * 100.0);
    }
}
