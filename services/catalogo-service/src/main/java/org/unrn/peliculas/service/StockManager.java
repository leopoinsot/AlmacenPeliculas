package org.unrn.peliculas.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.unrn.peliculas.model.entity.Pelicula;
import org.unrn.peliculas.repository.PeliculaRepository;

import java.util.Map;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StockManager {

    private final PeliculaRepository peliculaRepository;
    private final CatalogoEventService catalogoEventService;

    public StockManager(PeliculaRepository peliculaRepository, CatalogoEventService catalogoEventService) {
        this.peliculaRepository = peliculaRepository;
        this.catalogoEventService = catalogoEventService;
    }

    @Transactional
    public void descontar(Map<Long, Integer> cantidadesPorPelicula) {
        if (cantidadesPorPelicula == null || cantidadesPorPelicula.isEmpty()) {
            throw new IllegalArgumentException("Debe informarse al menos una película.");
        }
        cantidadesPorPelicula.forEach((peliculaId, cantidad) -> {
            if (peliculaId == null || cantidad == null || cantidad <= 0) {
                throw new IllegalArgumentException("La cantidad a descontar debe ser mayor a cero.");
            }
        });

        List<Long> peliculaIds = cantidadesPorPelicula.keySet().stream().sorted().toList();
        Map<Long, Pelicula> peliculas = peliculaRepository
                .findAllByIdForUpdate(peliculaIds).stream()
                .collect(Collectors.toMap(pelicula -> pelicula.toDTO().idPelicula(), Function.identity()));
        cantidadesPorPelicula.forEach((peliculaId, cantidad) -> {
            Pelicula pelicula = peliculas.get(peliculaId);
            if (pelicula == null) {
                throw new IllegalArgumentException("No existe película con id " + peliculaId);
            }
            if (!pelicula.tieneStockSuficiente(cantidad)) {
                throw new IllegalStateException(
                        "No hay suficiente stock para la película: " + pelicula.toDTO().titulo());
            }
        });
        cantidadesPorPelicula.forEach((peliculaId, cantidad) -> {
            Pelicula pelicula = peliculas.get(peliculaId);
            pelicula.reducirStock(cantidad);
            catalogoEventService.registrarStock(pelicula, "AJUSTE_ADMINISTRATIVO");
        });
    }
}
