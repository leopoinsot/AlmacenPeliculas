package org.unrn.peliculas.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.unrn.peliculas.model.Formato;
import org.unrn.peliculas.model.Genero;
import org.unrn.peliculas.model.entity.Actor;
import org.unrn.peliculas.model.entity.Director;
import org.unrn.peliculas.model.entity.Pelicula;
import org.unrn.peliculas.repository.ActorRepository;
import org.unrn.peliculas.repository.DirectorRepository;
import org.unrn.peliculas.repository.PeliculaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class PeliculaOptimisticLockConcurrencyTest {

    @Autowired
    private PeliculaRepository peliculaRepository;
    @Autowired
    private ActorRepository actorRepository;
    @Autowired
    private DirectorRepository directorRepository;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void dosEdicionesConcurrentesDeLaMismaPeliculaProducenConflictoYNoLostUpdate() throws Exception {
        Pelicula movie = peliculaRepository.saveAndFlush(new Pelicula(
                "Título original", LocalDate.of(2020, 1, 1),
                List.of(new Actor("Actor compartido")), List.of(new Director("Director compartido")),
                Formato.DVD, Genero.Accion, "Sinopsis", "Nuevo",
                "chica.jpg", "grande.jpg", 100.0, 5));
        Long peliculaId = movie.toDTO().idPelicula();
        CountDownLatch loaded = new CountDownLatch(2);
        CountDownLatch commit = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<Boolean> first = executor.submit(() -> editar(peliculaId, "Edición A", loaded, commit));
            Future<Boolean> second = executor.submit(() -> editar(peliculaId, "Edición B", loaded, commit));
            assertThat(loaded.await(10, TimeUnit.SECONDS)).isTrue();
            commit.countDown();

            List<Boolean> results = List.of(resultado(first), resultado(second));
            assertThat(results).containsExactlyInAnyOrder(true, false);
        } finally {
            commit.countDown();
            executor.shutdownNow();
        }

        String title = jdbcTemplate.queryForObject(
                "select titulo from pelicula where id_pelicula = ?", String.class, peliculaId);
        assertThat(title).isIn("Edición A", "Edición B");
        Long version = jdbcTemplate.queryForObject(
                "select version from pelicula where id_pelicula = ?", Long.class, peliculaId);
        assertThat(version).isEqualTo(1L);
    }

    private boolean editar(Long peliculaId, String titulo, CountDownLatch loaded, CountDownLatch commit)
            throws Exception {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        try {
            transaction.executeWithoutResult(status -> {
                Pelicula movie = peliculaRepository.findById(peliculaId).orElseThrow();
                movie.actualizarDatos(titulo, LocalDate.of(2020, 1, 1),
                        actorRepository.findAll(), directorRepository.findAll(),
                        Formato.DVD, Genero.Accion, "Sinopsis", "Nuevo",
                        "chica.jpg", "grande.jpg", 100.0, 5);
                loaded.countDown();
                try {
                    if (!commit.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("No se liberó la barrera de commit.");
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(exception);
                }
                peliculaRepository.flush();
            });
            return true;
        } catch (RuntimeException exception) {
            if (contieneConflictoOptimista(exception)) {
                return false;
            }
            throw exception;
        }
    }

    private static boolean resultado(Future<Boolean> future) throws Exception {
        try {
            return future.get(15, TimeUnit.SECONDS);
        } catch (ExecutionException exception) {
            throw new AssertionError("Falló una transacción de edición.", exception.getCause());
        }
    }

    private static boolean contieneConflictoOptimista(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof org.springframework.orm.ObjectOptimisticLockingFailureException
                    || cause instanceof jakarta.persistence.OptimisticLockException) {
                return true;
            }
        }
        return false;
    }
}
