package com.villacrespo.back.repository;

import com.villacrespo.back.model.Edificio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EdificioRepository extends JpaRepository<Edificio, Long> {

    // Trae el listado liviano y paginado por manzana (o todos si manzanaId es null)
    @Query("""
        SELECT e.id AS id,
               e.direccion AS direccion,
               e.categoria AS categoria,
               e.cantidadPisos AS cantidadPisos,
               e.departamentosPorPiso AS departamentosPorPiso,
               COUNT(d.id) AS totalDepartamentos
        FROM Edificio e
        LEFT JOIN e.departamentos d
        WHERE (:manzanaId IS NULL OR e.manzana.id = :manzanaId)
        GROUP BY e.id, e.direccion, e.categoria, e.cantidadPisos, e.departamentosPorPiso
    """)
    Page<EdificioResumen> findResumen(@Param("manzanaId") Long manzanaId, Pageable pageable);

    // Solo para el detalle de 1 edificio: 1 sola query con sus departamentos
    @Query("SELECT e FROM Edificio e LEFT JOIN FETCH e.departamentos WHERE e.id = :id")
    Optional<Edificio> findByIdConDepartamentos(@Param("id") Long id);

    interface EdificioResumen {
        Long getId();
        String getDireccion();
        String getCategoria();
        Integer getCantidadPisos();
        Integer getDepartamentosPorPiso();
        Long getTotalDepartamentos();
    }
}