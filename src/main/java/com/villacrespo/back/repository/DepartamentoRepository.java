package com.villacrespo.back.repository;

import com.villacrespo.back.dto.RevisitaDTO;
import com.villacrespo.back.model.Departamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DepartamentoRepository extends JpaRepository<Departamento, Long> {
    @Query("""
    SELECT new com.villacrespo.back.dto.RevisitaDTO(
        d.id, d.piso, d.letra, d.estado, d.tocar,
        d.observaciones, d.ultimaFechaTrabajada,
        e.id, e.direccion
    )
    FROM Departamento d
    LEFT JOIN d.edificio e
    WHERE d.publicador.id = :publicadorId
      AND d.estado = :estado
    ORDER BY d.ultimaFechaTrabajada DESC
""")
    List<RevisitaDTO> findRevisitasByPublicadorIdAndEstado(
            @Param("publicadorId") Long publicadorId,
            @Param("estado") String estado
    );
}