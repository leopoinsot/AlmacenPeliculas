package org.unrn.peliculas.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.unrn.peliculas.model.entity.Descuento;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface DescuentoRepository extends JpaRepository<Descuento, Long> {

    @Query("""
            select d from Descuento d
            where d.peliculaId in :peliculaIds
              and d.publicado = true
              and d.fechaInicio <= :ahora
              and d.fechaFin >= :ahora
            order by d.peliculaId, d.fechaInicio
            """)
    List<Descuento> findVigentes(
            @Param("peliculaIds") Collection<Long> peliculaIds,
            @Param("ahora") LocalDateTime ahora);

    @Query("""
            select d from Descuento d
            where d.publicado = true
              and d.fechaInicio <= :ahora
              and d.fechaFin >= :ahora
            order by d.fechaInicio
            """)
    List<Descuento> findAllPublicadosVigentes(@Param("ahora") LocalDateTime ahora);
}
