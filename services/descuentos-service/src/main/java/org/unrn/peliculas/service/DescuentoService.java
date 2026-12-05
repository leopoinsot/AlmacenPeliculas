package org.unrn.peliculas.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.unrn.peliculas.model.dto.DescuentoDTO;
import org.unrn.peliculas.model.dto.DescuentoRequest;
import org.unrn.peliculas.model.entity.Descuento;
import org.unrn.peliculas.repository.DescuentoRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class DescuentoService {

    private static final int MAX_PELICULAS_POR_CONSULTA = 100;
    private final DescuentoRepository repository;
    private final Clock clock;

    public DescuentoService(DescuentoRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<DescuentoDTO> vigentes(Collection<Long> peliculaIds) {
        validarPeliculaIds(peliculaIds);
        List<Descuento> descuentos = repository.findVigentes(peliculaIds, LocalDateTime.now(clock));
        Set<Long> peliculasConDescuento = new HashSet<>();
        for (Descuento descuento : descuentos) {
            if (!peliculasConDescuento.add(descuento.peliculaId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Hay más de un descuento vigente para la película " + descuento.peliculaId());
            }
        }
        return descuentos.stream().map(DescuentoDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public List<DescuentoDTO> todos() {
        return repository.findAll().stream().map(DescuentoDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public List<DescuentoDTO> publicadosVigentes() {
        List<Descuento> descuentos = repository.findAllPublicadosVigentes(LocalDateTime.now(clock));
        return descuentos.stream().map(DescuentoDTO::from).toList();
    }

    @Transactional
    public DescuentoDTO crear(DescuentoRequest request) {
        Descuento descuento = nuevoDescuento(request);
        return DescuentoDTO.from(repository.save(descuento));
    }

    @Transactional
    public DescuentoDTO actualizar(Long id, DescuentoRequest request) {
        Descuento descuento = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe el descuento."));
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del descuento son obligatorios.");
        }
        try {
            descuento.actualizar(
                    request.peliculaId(),
                    request.fechaInicio(),
                    request.fechaFin(),
                    request.porcentaje());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }
        return DescuentoDTO.from(repository.save(descuento));
    }

    @Transactional
    public DescuentoDTO alternarPublicacion(Long id) {
        Descuento descuento = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe el descuento."));
        try {
            descuento.cambiarPublicado(!descuento.publicado(), LocalDateTime.now(clock));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }
        return DescuentoDTO.from(repository.save(descuento));
    }

    @Transactional
    public void eliminar(Long id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe el descuento.");
        }
        repository.deleteById(id);
    }

    private Descuento nuevoDescuento(DescuentoRequest request) {
        try {
            if (request == null) {
                throw new IllegalArgumentException("Los datos del descuento son obligatorios.");
            }
            return new Descuento(
                    request.peliculaId(),
                    request.fechaInicio(),
                    request.fechaFin(),
                    request.porcentaje());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }
    }

    private void validarPeliculaIds(Collection<Long> peliculaIds) {
        if (peliculaIds == null || peliculaIds.isEmpty()
                || peliculaIds.size() > MAX_PELICULAS_POR_CONSULTA
                || peliculaIds.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Debe indicar entre 1 y " + MAX_PELICULAS_POR_CONSULTA + " ids de película positivos.");
        }
    }
}
