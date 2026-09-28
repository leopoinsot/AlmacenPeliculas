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
import org.unrn.peliculas.util.Mapper;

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
        Pelicula pelicula = new Pelicula(
                p.titulo(), p.fechaSalida(),
                resolverActores(p.actores()), resolverDirectores(p.directores()),
                p.formato(), p.genero(), p.sinopsis(), p.condicion(),
                p.imagenChica(), p.imagenGrande(), p.precio(), 1);

        return Mapper.peliculaToDTO(peliculaRepository.save(pelicula));
    }

    @Override
    public PeliculaDTO obtenerPelicula(Long id) {
        return peliculaRepository.findById(id)
                .map(Mapper::peliculaToDTO)
                .orElseThrow(() -> new NoSuchElementException(
                        "No existe película con id " + id));
    }

    @Override
    public List<PeliculaDTO> obtenerPeliculas(int page) {
        Pageable pageable = PageRequest.of(page, SIZE, Sort.by("fechaSalida").descending());
        return peliculaRepository.findAll(pageable)
                .stream()
                .map(Mapper::peliculaToDTO)
                .toList();
    }

    @Override
    @Transactional
    public PeliculaDTO actualizarPelicula(Long id, PeliculaDTO dto) {
        Pelicula p = peliculaRepository.findById(id)
                .orElseThrow(() -> new PeliculaNotFoundException("No existe película con id " + id));

        p.setTitulo(dto.titulo());
        p.setFechaSalida(dto.fechaSalida());
        p.setActores(resolverActores(dto.actores()));
        p.setDirectores(resolverDirectores(dto.directores()));
        p.setFormato(dto.formato());
        p.setGenero(dto.genero());
        p.setSinopsis(dto.sinopsis());
        p.setCondicion(dto.condicion());
        p.setImagenChica(dto.imagenChica());
        p.setImagenGrande(dto.imagenGrande());
        p.setPrecio(dto.precio());
        p.setStock(dto.stock());

        return Mapper.peliculaToDTO(peliculaRepository.save(p));
    }

    @Override
    public void eliminarPelicula(Long id) {
        if (!peliculaRepository.existsById(id)) {
            throw new PeliculaNotFoundException("No existe película con id " + id);
        }
        peliculaRepository.deleteById(id);
    }

    private List<Actor> resolverActores(List<ActorDTO> dtos) {
        return dtos.stream().map(this::resolverActor).toList();
    }

    private List<Director> resolverDirectores(List<DirectorDTO> dtos) {
        return dtos.stream().map(this::resolverDirector).toList();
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
