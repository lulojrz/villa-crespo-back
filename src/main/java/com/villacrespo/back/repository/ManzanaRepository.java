package com.villacrespo.back.repository;

import com.villacrespo.back.dto.ManzanaResumenDTO;
import com.villacrespo.back.model.Manzana;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ManzanaRepository extends JpaRepository<Manzana, Long> {

    // Trae las manzanas de un territorio con el conteo de edificios (1 sola query, sin traer listas)
    @Query("""
        SELECT new com.villacrespo.back.dto.ManzanaResumenDTO(
            m.id,
            m.nombre,
            m.calleNorte,
            m.calleSur,
            m.calleEste,
            m.calleOeste,
            m.ultimaFechaTrabajada,
            m.completada,
            COUNT(e.id)
        )
        FROM Manzana m
        LEFT JOIN m.edificios e
        WHERE m.territorio.id = :territorioId
        GROUP BY m.id, m.nombre, m.calleNorte, m.calleSur, m.calleEste, m.calleOeste, m.ultimaFechaTrabajada, m.completada
        ORDER BY m.nombre ASC
    """)
    List<ManzanaResumenDTO> findResumenByTerritorioId(@Param("territorioId") Long territorioId);

    // Listado general paginado (para administración si hace falta)
    @Query(value = """
        SELECT new com.villacrespo.back.dto.ManzanaResumenDTO(
            m.id,
            m.nombre,
            m.calleNorte,
            m.calleSur,
            m.calleEste,
            m.calleOeste,
            m.ultimaFechaTrabajada,
            m.completada,
            COUNT(e.id)
        )
        FROM Manzana m
        LEFT JOIN m.edificios e
        GROUP BY m.id, m.nombre, m.calleNorte, m.calleSur, m.calleEste, m.calleOeste, m.ultimaFechaTrabajada, m.completada
    """,
            countQuery = "SELECT COUNT(m) FROM Manzana m")
    Page<ManzanaResumenDTO> findAllResumenPaginado(Pageable pageable);
}