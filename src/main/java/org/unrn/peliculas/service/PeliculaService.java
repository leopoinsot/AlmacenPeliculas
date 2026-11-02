package org.unrn.peliculas.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.unrn.peliculas.model.dto.ActorDTO;
import org.unrn.peliculas.model.dto.DirectorDTO;
import org.unrn.peliculas.model.dto.PeliculaDTO;
import org.unrn.peliculas.model.entity.Actor;
import org.unrn.peliculas.model.entity.Director;
import org.unrn.peliculas.model.entity.Pelicula;
import org.unrn.peliculas.model.exception.PeliculaNotFoundException;
import org.unrn.peliculas.repository.ActorRepository;
import org.unrn.peliculas.repository.DirectorRepository;
import org.unrn.peliculas.repository.PeliculaRepository;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class PeliculaService implements IPeliculaService {
    private static final int SIZE = 20;

    @Autowired
    private PeliculaRepository peliculaRepository;
    @Autowired
    private ActorRepository actorRepository;
    @Autowired
    private DirectorRepository directorRepository;

    @Override
    @Transactional
    public PeliculaDTO crearPelicula(PeliculaDTO p) {
        var pelicula = new Pelicula(
                p.titulo(),
                p.fechaSalida(),
                resolverActores(p.actores()),
                resolverDirectores(p.directores()),
                p.formato(),
                p.genero(),
                p.sinopsis(),
                p.condicion(),
                p.imagenChica(),
                p.imagenGrande(),
                p.precio(),
                p.stock()
        );

        var peliculaGuardada = peliculaRepository.save(pelicula);

        return peliculaGuardada.toDTO();
    }

    @Override
    @Transactional(readOnly = true)
    public PeliculaDTO obtenerPelicula(Long id) {
        return peliculaRepository.findById(id)
                .map(Pelicula::toDTO)
                .orElseThrow(() -> new NoSuchElementException(
                        "No existe película con id " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PeliculaDTO> obtenerPeliculas(int page) {
        Pageable pageable = PageRequest.of(page, SIZE, Sort.by("fechaSalida").descending());
        return peliculaRepository.findAll(pageable)
                .stream()
                .map(Pelicula::toDTO)
                .toList();
    }

    @Override
    @Transactional
    public PeliculaDTO actualizarPelicula(Long id, PeliculaDTO dto) {
        Pelicula p = peliculaRepository.findById(id)
                .orElseThrow(() -> new PeliculaNotFoundException("No existe película con id " + id));

        p.setTitulo(dto.titulo());
        p.setFechaSalida(dto.fechaSalida());

        // Limpiar y agregar a la colección existente (requerido por Hibernate)
        p.getActores().clear();
        p.getActores().addAll(resolverActores(dto.actores()));

        p.getDirectores().clear();
        p.getDirectores().addAll(resolverDirectores(dto.directores()));

        p.setFormato(dto.formato());
        p.setGenero(dto.genero());
        p.setSinopsis(dto.sinopsis());
        p.setCondicion(dto.condicion());
        p.setImagenChica(dto.imagenChica());
        p.setImagenGrande(dto.imagenGrande());
        p.setPrecio(dto.precio());
        p.setStock(dto.stock());

        return peliculaRepository.save(p).toDTO();
    }

    @Override
    @Transactional
    public void eliminarPelicula(Long id) {
        if (!peliculaRepository.existsById(id)) {
            throw new PeliculaNotFoundException("No existe película con id " + id);
        }
        peliculaRepository.deleteById(id);
    }

    // --- GESTIÓN DE ACTORES ---

    @Override
    @Transactional(readOnly = true)
    public List<ActorDTO> obtenerActores() {
        return actorRepository.findAll()
                .stream()
                .map(Actor::toDTO)
                .toList();
    }

    @Override
    @Transactional
    public ActorDTO crearActor(ActorDTO dto) {
        Actor actor = new Actor(dto.actor());
        return actorRepository.save(actor).toDTO();
    }

    @Override
    @Transactional
    public void eliminarActor(Long id) {
        if (!actorRepository.existsById(id)) {
            throw new NoSuchElementException("No existe actor con id " + id);
        }
        actorRepository.deleteById(id);
    }

    // --- GESTIÓN DE DIRECTORES ---

    @Override
    @Transactional(readOnly = true)
    public List<DirectorDTO> obtenerDirectores() {
        return directorRepository.findAll()
                .stream()
                .map(Director::toDTO)
                .toList();
    }

    @Override
    @Transactional
    public DirectorDTO crearDirector(DirectorDTO dto) {
        Director director = new Director(dto.director());
        return directorRepository.save(director).toDTO();
    }

    @Override
    @Transactional
    public void eliminarDirector(Long id) {
        if (!directorRepository.existsById(id)) {
            throw new NoSuchElementException("No existe director con id " + id);
        }
        directorRepository.deleteById(id);
    }

    // --- MÉTODOS PRIVADOS ---
    private List<Actor> resolverActores(List<ActorDTO> dtos) {
        if (dtos == null) return List.of();
        return dtos.stream()
                .filter(dto -> dto != null && dto.actor() != null && !dto.actor().isBlank())
                .map(this::resolverActor)
                .toList();
    }

    private List<Director> resolverDirectores(List<DirectorDTO> dtos) {
        if (dtos == null) return List.of();
        return dtos.stream()
                .filter(dto -> dto != null && dto.director() != null && !dto.director().isBlank())
                .map(this::resolverDirector)
                .toList();
    }

    private Actor resolverActor(ActorDTO dto) {
        if (dto.idActor() != null) {
            Optional<Actor> existente = actorRepository.findById(dto.idActor());
            if (existente.isPresent()) {
                return existente.get();
            }
        }
        return actorRepository.findByActor(dto.actor())
                .orElseGet(() -> actorRepository.save(new Actor(dto.actor())));
    }

    private Director resolverDirector(DirectorDTO dto) {
        if (dto.idDirector() != null) {
            Optional<Director> existente = directorRepository.findById(dto.idDirector());
            if (existente.isPresent()) {
                return existente.get();
            }
        }
        return directorRepository.findByDirector(dto.director())
                .orElseGet(() -> directorRepository.save(new Director(dto.director())));
    }
}