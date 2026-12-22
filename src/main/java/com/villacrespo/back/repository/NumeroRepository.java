package com.villacrespo.back.repository;

import com.villacrespo.back.model.Numero;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NumeroRepository extends JpaRepository<Numero, Long> {

    @Query("""
        SELECT n FROM Numero n
        WHERE (:busqueda IS NULL OR :busqueda = ''
               OR LOWER(n.direccion) LIKE LOWER(CONCAT('%', :busqueda, '%'))
               OR LOWER(n.numero) LIKE LOWER(CONCAT('%', :busqueda, '%'))
               OR LOWER(n.edificio) LIKE LOWER(CONCAT('%', :busqueda, '%')))
          AND (:territorio IS NULL OR :territorio = '' OR LOWER(n.territorio) = LOWER(:territorio))
          AND (:contesta IS NULL OR n.contesta = :contesta)
          AND (:tocar IS NULL OR n.tocar = :tocar)
          AND (:ultUsuario IS NULL OR :ultUsuario = '' OR LOWER(n.ultUsuario.usuario) = LOWER(:ultUsuario))
    """)
    Page<Numero> buscarPaginado(
            @Param("busqueda") String busqueda,
            @Param("territorio") String territorio,
            @Param("contesta") Boolean contesta,
            @Param("tocar") Boolean tocar,
            @Param("ultUsuario") String ultUsuario,
            Pageable pageable
    );


    @Modifying
    @Transactional
    @Query("UPDATE Numero n SET n.contesta = false WHERE n.id IN :ids")
    int reiniciarContestaPorIds(@Param("ids") List<Long> ids);
}