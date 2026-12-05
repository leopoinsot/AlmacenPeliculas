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

import java.util.ArrayList;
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
    @Autowired
    private CatalogoEventService catalogoEventService;

    @Override
    @Transactional
    public PeliculaDTO crearPelicula(PeliculaDTO peliculaDTO) {

        List<Actor> actoresResueltos = resolverActores(peliculaDTO.actores());
        List<Director> directoresResueltos = resolverDirectores(peliculaDTO.directores());

        var pelicula = new Pelicula(
                peliculaDTO.titulo(),
                peliculaDTO.fechaSalida(),
                actoresResueltos,
                directoresResueltos,
                peliculaDTO.formato(),
                peliculaDTO.genero(),
                peliculaDTO.sinopsis(),
                peliculaDTO.condicion(),
                peliculaDTO.imagenChica(),
                peliculaDTO.imagenGrande(),
                peliculaDTO.precio(),
                peliculaDTO.stock()
        );

        var peliculaGuardada = peliculaRepository.save(pelicula);
        peliculaRepository.flush();
        catalogoEventService.registrarCreacion(peliculaGuardada);

        return peliculaGuardada.toDTO();
    }

    private List<Actor> resolverActores(List<ActorDTO> actoresDTO) {
        List<Actor> actores = new ArrayList<>();
        for (ActorDTO actorDTO : actoresDTO) {
            Actor actor = actorDTO.idActor() == null
                    ? null
                    : actorRepository.findById(actorDTO.idActor()).orElse(null);
            if (actor == null) {
                actor = actorRepository.findByActor(actorDTO.actor())
                        .orElseGet(() -> actorRepository.save(new Actor(actorDTO.actor())));
            }
            actores.add(actor);
        }
        return actores;
    }

    private List<Director> resolverDirectores(List<DirectorDTO> directoresDTO) {
        List<Director> directores = new ArrayList<>();
        for (DirectorDTO directorDTO : directoresDTO) {
            Director director = directorDTO.idDirector() == null
                    ? null
                    : directorRepository.findById(directorDTO.idDirector()).orElse(null);
            if (director == null) {
                director = directorRepository.findByDirector(directorDTO.director())
                        .orElseGet(() -> directorRepository.save(new Director(directorDTO.director())));
            }
            directores.add(director);
        }
        return directores;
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
    public PeliculaDTO actualizarPelicula(Long id, PeliculaDTO peliculaDTO) {
        Pelicula p = peliculaRepository.findById(id)
                .orElseThrow(() -> new PeliculaNotFoundException("No existe película con id " + id));
        int stockAnterior = p.stock();

        List<Actor> actoresResueltos = resolverActores(peliculaDTO.actores());
        List<Director> directoresResueltos = resolverDirectores(peliculaDTO.directores());

        p.actualizarDatos(
                peliculaDTO.titulo(),
                peliculaDTO.fechaSalida(),
                actoresResueltos,
                directoresResueltos,
                peliculaDTO.formato(),
                peliculaDTO.genero(),
                peliculaDTO.sinopsis(),
                peliculaDTO.condicion(),
                peliculaDTO.imagenChica(),
                peliculaDTO.imagenGrande(),
                peliculaDTO.precio(),
                peliculaDTO.stock()
        );

        Pelicula actualizada = peliculaRepository.save(p);
        catalogoEventService.registrarActualizacion(actualizada, stockAnterior != actualizada.stock());
        return actualizada.toDTO();
    }

    @Override
    @Transactional
    public void eliminarPelicula(Long id) {
        Pelicula pelicula = peliculaRepository.findById(id)
                .orElseThrow(() -> new PeliculaNotFoundException("No existe película con id " + id));
        catalogoEventService.registrarEliminacion(id);
        peliculaRepository.delete(pelicula);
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
}