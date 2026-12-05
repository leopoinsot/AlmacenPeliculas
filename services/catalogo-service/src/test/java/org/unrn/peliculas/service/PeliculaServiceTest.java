package org.unrn.peliculas.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;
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

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests unitarios del service: se mockean los tres repositorios, no hay contexto
 * de Spring ni base de datos real involucrada.
 */
@ExtendWith(MockitoExtension.class)
class PeliculaServiceTest {

    @Mock
    private PeliculaRepository peliculaRepository;
    @Mock
    private ActorRepository actorRepository;
    @Mock
    private DirectorRepository directorRepository;
    @Mock
    private CatalogoEventService catalogoEventService;

    private PeliculaService peliculaService;

    @BeforeEach
    void setUp() {
        peliculaService = new PeliculaService();
        // Como los campos son privados con @Autowired, se inyectan por reflexión
        // vía setField para no tener que exponer setters solo para testing.
        setField(peliculaService, "peliculaRepository", peliculaRepository);
        setField(peliculaService, "actorRepository", actorRepository);
        setField(peliculaService, "directorRepository", directorRepository);
        setField(peliculaService, "catalogoEventService", catalogoEventService);
    }

    private static void setField(Object target, String fieldName, Object value) {
        try {
            var field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private PeliculaDTO dtoConActorYDirector(ActorDTO actorDTO, DirectorDTO directorDTO) {
        return new PeliculaDTO(
                null, "Matrix", LocalDate.of(1999, 3, 31),
                List.of(actorDTO), List.of(directorDTO),
                Formato.BlueRay, Genero.Ciencia_Ficcion,
                "Sinopsis", "Nuevo", "chica.jpg", "grande.jpg", 4999.99, 4999.99, 99);
    }

    // ---------- crearPelicula: resolución de actor/director ----------

    @Test
    void crearPelicula_actorYDirectorNuevos_seCreanYguardan() {
        ActorDTO actorDTO = new ActorDTO(null, "Actor Nuevo");
        DirectorDTO directorDTO = new DirectorDTO(null, "Director Nuevo");
        PeliculaDTO dto = dtoConActorYDirector(actorDTO, directorDTO);

        when(actorRepository.findByActor("Actor Nuevo")).thenReturn(Optional.empty());
        when(actorRepository.save(any(Actor.class))).thenAnswer(inv -> inv.getArgument(0));
        when(directorRepository.findByDirector("Director Nuevo")).thenReturn(Optional.empty());
        when(directorRepository.save(any(Director.class))).thenAnswer(inv -> inv.getArgument(0));
        when(peliculaRepository.save(any(Pelicula.class))).thenAnswer(inv -> inv.getArgument(0));

        PeliculaDTO resultado = peliculaService.crearPelicula(dto);

        assertThat(resultado.titulo()).isEqualTo("Matrix");
        assertThat(resultado.actores()).extracting(ActorDTO::actor).containsExactly("Actor Nuevo");
        assertThat(resultado.directores()).extracting(DirectorDTO::director).containsExactly("Director Nuevo");
        assertThat(resultado.stock()).isEqualTo(99);
        verify(actorRepository).save(any(Actor.class));
        verify(directorRepository).save(any(Director.class));
    }

    @Test
    void crearPelicula_actorEncontradoPorId_noLoVuelveACrear() {
        Actor actorExistente = mock(Actor.class);
        when(actorExistente.toDTO()).thenReturn(new ActorDTO(5L, "Actor Existente"));

        ActorDTO actorDTO = new ActorDTO(5L, "Actor Existente");
        DirectorDTO directorDTO = new DirectorDTO(1L, "Director X");
        Director directorExistente = mock(Director.class);
        when(directorExistente.toDTO()).thenReturn(new DirectorDTO(1L, "Director X"));

        when(actorRepository.findById(5L)).thenReturn(Optional.of(actorExistente));
        when(directorRepository.findById(1L)).thenReturn(Optional.of(directorExistente));
        when(peliculaRepository.save(any(Pelicula.class))).thenAnswer(inv -> inv.getArgument(0));

        PeliculaDTO resultado = peliculaService.crearPelicula(dtoConActorYDirector(actorDTO, directorDTO));

        assertThat(resultado.actores()).extracting(ActorDTO::actor).containsExactly("Actor Existente");
        verify(actorRepository, never()).findByActor(any());
        verify(actorRepository, never()).save(any());
        verify(directorRepository, never()).findByDirector(any());
        verify(directorRepository, never()).save(any());
    }

    @Test
    void crearPelicula_idActorInexistente_caeAResolverPorNombre() {
        ActorDTO actorDTO = new ActorDTO(123L, "Actor Reencontrado");
        DirectorDTO directorDTO = new DirectorDTO(null, "Director Nuevo");

        Actor actorPorNombre = mock(Actor.class);
        when(actorPorNombre.toDTO()).thenReturn(new ActorDTO(null, "Actor Reencontrado"));

        when(actorRepository.findById(123L)).thenReturn(Optional.empty());
        when(actorRepository.findByActor("Actor Reencontrado")).thenReturn(Optional.of(actorPorNombre));
        when(directorRepository.findByDirector("Director Nuevo")).thenReturn(Optional.empty());
        when(directorRepository.save(any(Director.class))).thenAnswer(inv -> inv.getArgument(0));
        when(peliculaRepository.save(any(Pelicula.class))).thenAnswer(inv -> inv.getArgument(0));

        PeliculaDTO resultado = peliculaService.crearPelicula(dtoConActorYDirector(actorDTO, directorDTO));

        assertThat(resultado.actores()).extracting(ActorDTO::actor).containsExactly("Actor Reencontrado");
        verify(actorRepository).findById(123L);
        verify(actorRepository).findByActor("Actor Reencontrado");
        verify(actorRepository, never()).save(any());
    }

    @Test
    void crearPelicula_idDirectorInexistente_caeAResolverPorNombre() {
        ActorDTO actorDTO = new ActorDTO(null, "Actor Nuevo");
        DirectorDTO directorDTO = new DirectorDTO(456L, "Director Reencontrado");

        Actor actorNuevo = mock(Actor.class);
        when(actorNuevo.toDTO()).thenReturn(new ActorDTO(null, "Actor Nuevo"));
        when(actorRepository.findByActor("Actor Nuevo")).thenReturn(Optional.empty());
        when(actorRepository.save(any(Actor.class))).thenReturn(actorNuevo);

        Director directorPorNombre = mock(Director.class);
        when(directorPorNombre.toDTO()).thenReturn(new DirectorDTO(null, "Director Reencontrado"));

        when(directorRepository.findById(456L)).thenReturn(Optional.empty());
        when(directorRepository.findByDirector("Director Reencontrado")).thenReturn(Optional.of(directorPorNombre));
        when(peliculaRepository.save(any(Pelicula.class))).thenAnswer(inv -> inv.getArgument(0));

        PeliculaDTO resultado = peliculaService.crearPelicula(dtoConActorYDirector(actorDTO, directorDTO));

        assertThat(resultado.directores()).extracting(DirectorDTO::director).containsExactly("Director Reencontrado");
        verify(directorRepository).findById(456L);
        verify(directorRepository).findByDirector("Director Reencontrado");
        verify(directorRepository, never()).save(any());
    }

    // ---------- obtenerPelicula ----------

    @Test
    void obtenerPelicula_existente_devuelveDTO() {
        Pelicula pelicula = new Pelicula(
                "Matrix", LocalDate.of(1999, 3, 31),
                List.of(new Actor("Keanu Reeves")), List.of(new Director("Lana Wachowski")),
                Formato.DVD, Genero.Accion, "sinopsis", "Usado", "c.jpg", "g.jpg", 100.0, 3);
        when(peliculaRepository.findById(1L)).thenReturn(Optional.of(pelicula));

        PeliculaDTO resultado = peliculaService.obtenerPelicula(1L);

        assertThat(resultado.titulo()).isEqualTo("Matrix");
    }

    @Test
    void obtenerPelicula_inexistente_lanzaNoSuchElementException() {
        when(peliculaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> peliculaService.obtenerPelicula(99L))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("99");
    }

    // ---------- obtenerPeliculas (paginación) ----------

    @Test
    void obtenerPeliculas_pideLaPaginaOrdenadaPorFechaDescendente() {
        Pelicula pelicula = new Pelicula(
                "Matrix", LocalDate.of(1999, 3, 31),
                List.of(new Actor("Keanu Reeves")), List.of(new Director("Lana Wachowski")),
                Formato.DVD, Genero.Accion, "sinopsis", "Usado", "c.jpg", "g.jpg", 100.0, 3);
        when(peliculaRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(pelicula)));

        List<PeliculaDTO> resultado = peliculaService.obtenerPeliculas(2);

        assertThat(resultado).hasSize(1);
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(peliculaRepository).findAll(captor.capture());
        Pageable pageable = captor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(2);
        assertThat(pageable.getPageSize()).isEqualTo(20);
        assertThat(pageable.getSort().getOrderFor("fechaSalida").isDescending()).isTrue();
    }

    // ---------- actualizarPelicula ----------

    @Test
    void actualizarPelicula_existente_actualizaYDevuelveDTO() {
        Pelicula existente = new Pelicula(
                "Titulo Viejo", LocalDate.of(2000, 1, 1),
                List.of(new Actor("Actor Viejo")), List.of(new Director("Director Viejo")),
                Formato.VHS, Genero.Drama, "vieja sinopsis", "Usado", "c.jpg", "g.jpg", 50.0, 1);
        when(peliculaRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(actorRepository.findByActor("Actor Nuevo")).thenReturn(Optional.empty());
        when(actorRepository.save(any(Actor.class))).thenAnswer(inv -> inv.getArgument(0));
        when(directorRepository.findByDirector("Director Nuevo")).thenReturn(Optional.empty());
        when(directorRepository.save(any(Director.class))).thenAnswer(inv -> inv.getArgument(0));
        when(peliculaRepository.save(any(Pelicula.class))).thenAnswer(inv -> inv.getArgument(0));

        PeliculaDTO dtoActualizado = dtoConActorYDirector(
                new ActorDTO(null, "Actor Nuevo"), new DirectorDTO(null, "Director Nuevo"));

        PeliculaDTO resultado = peliculaService.actualizarPelicula(1L, dtoActualizado);

        assertThat(resultado.titulo()).isEqualTo("Matrix");
        assertThat(resultado.stock()).isEqualTo(99);
        verify(peliculaRepository).save(existente);
    }

    @Test
    void actualizarPelicula_inexistente_lanzaPeliculaNotFoundException() {
        when(peliculaRepository.findById(99L)).thenReturn(Optional.empty());
        PeliculaDTO dto = dtoConActorYDirector(
                new ActorDTO(null, "A"), new DirectorDTO(null, "D"));

        assertThatThrownBy(() -> peliculaService.actualizarPelicula(99L, dto))
                .isInstanceOf(PeliculaNotFoundException.class)
                .hasMessageContaining("99");

        verify(peliculaRepository, never()).save(any());
    }

    // ---------- eliminarPelicula ----------

    @Test
    void eliminarPelicula_existente_publicaTombstoneYEliminaEntidad() {
        Pelicula pelicula = new Pelicula(
                "Matrix", LocalDate.of(1999, 3, 31),
                List.of(new Actor("Actor")), List.of(new Director("Director")),
                Formato.DVD, Genero.Accion, "sinopsis", "Usado", "c.jpg", "g.jpg", 100.0, 3);
        setField(pelicula, "idPelicula", 1L);
        when(peliculaRepository.findById(1L)).thenReturn(Optional.of(pelicula));

        peliculaService.eliminarPelicula(1L);

        verify(catalogoEventService).registrarEliminacion(1L);
        verify(peliculaRepository).delete(pelicula);
    }

    @Test
    void eliminarPelicula_inexistente_lanzaPeliculaNotFoundException() {
        when(peliculaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> peliculaService.eliminarPelicula(99L))
                .isInstanceOf(PeliculaNotFoundException.class)
                .hasMessageContaining("99");

        verify(peliculaRepository, never()).delete(any(Pelicula.class));
    }

    // ---------- Gestión de Actores ----------

    @Test
    void obtenerActores_devuelveListaDeActorDTO() {
        Actor actor = mock(Actor.class);
        when(actor.toDTO()).thenReturn(new ActorDTO(1L, "Keanu Reeves"));
        when(actorRepository.findAll()).thenReturn(List.of(actor));

        List<ActorDTO> resultado = peliculaService.obtenerActores();

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).actor()).isEqualTo("Keanu Reeves");
    }

    @Test
    void crearActor_guardaYDevuelveDTO() {
        ActorDTO dto = new ActorDTO(null, "Tom Cruise");
        Actor actorGuardado = mock(Actor.class);
        when(actorGuardado.toDTO()).thenReturn(new ActorDTO(10L, "Tom Cruise"));

        when(actorRepository.save(any(Actor.class))).thenReturn(actorGuardado);

        ActorDTO resultado = peliculaService.crearActor(dto);

        assertThat(resultado.idActor()).isEqualTo(10L);
        assertThat(resultado.actor()).isEqualTo("Tom Cruise");
        verify(actorRepository).save(any(Actor.class));
    }

    @Test
    void eliminarActor_existente_eliminaCorrectamente() {
        when(actorRepository.existsById(1L)).thenReturn(true);

        peliculaService.eliminarActor(1L);

        verify(actorRepository).deleteById(1L);
    }

    @Test
    void eliminarActor_inexistente_lanzaNoSuchElementException() {
        when(actorRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> peliculaService.eliminarActor(99L))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("99");

        verify(actorRepository, never()).deleteById(any());
    }

    // ---------- Gestión de Directores ----------

    @Test
    void obtenerDirectores_devuelveListaDeDirectorDTO() {
        Director director = mock(Director.class);
        when(director.toDTO()).thenReturn(new DirectorDTO(2L, "Christopher Nolan"));
        when(directorRepository.findAll()).thenReturn(List.of(director));

        List<DirectorDTO> resultado = peliculaService.obtenerDirectores();

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).director()).isEqualTo("Christopher Nolan");
    }

    @Test
    void crearDirector_guardaYDevuelveDTO() {
        DirectorDTO dto = new DirectorDTO(null, "Quentin Tarantino");
        Director directorGuardado = mock(Director.class);
        when(directorGuardado.toDTO()).thenReturn(new DirectorDTO(20L, "Quentin Tarantino"));

        when(directorRepository.save(any(Director.class))).thenReturn(directorGuardado);

        DirectorDTO resultado = peliculaService.crearDirector(dto);

        assertThat(resultado.idDirector()).isEqualTo(20L);
        assertThat(resultado.director()).isEqualTo("Quentin Tarantino");
        verify(directorRepository).save(any(Director.class));
    }

    @Test
    void eliminarDirector_existente_eliminaCorrectamente() {
        when(directorRepository.existsById(1L)).thenReturn(true);

        peliculaService.eliminarDirector(1L);

        verify(directorRepository).deleteById(1L);
    }

    @Test
    void eliminarDirector_inexistente_lanzaNoSuchElementException() {
        when(directorRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> peliculaService.eliminarDirector(99L))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessageContaining("99");

        verify(directorRepository, never()).deleteById(any());
    }
}