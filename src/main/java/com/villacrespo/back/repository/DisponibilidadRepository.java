package com.villacrespo.back.repository;

import com.villacrespo.back.model.Disponibilidad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalTime;
import java.util.List;

@Repository
public interface DisponibilidadRepository extends JpaRepository<Disponibilidad, Long> {

    List<Disponibilidad> findByUsuarioIdOrderByDiaSemanaAscHoraAsc(Long usuarioId);

    // Trae solo los que coinciden con un día y hora (ideal al armar el programa de salidas)
    @Query("""
        SELECT d FROM Disponibilidad d
        JOIN FETCH d.usuario u
        WHERE UPPER(d.diaSemana) = UPPER(:diaSemana)
          AND d.hora = :hora
        ORDER BY u.apellido ASC, u.nombre ASC
    """)
    List<Disponibilidad> findByDiaYHoraConUsuario(
            @Param("diaSemana") String diaSemana,
            @Param("hora") LocalTime hora
    );

    // Trae todo el mapa de disponibilidades en 1 sola query (sin N+1)
    @Query("""
        SELECT d FROM Disponibilidad d
        JOIN FETCH d.usuario u
        ORDER BY d.diaSemana ASC, d.hora ASC, u.apellido ASC
    """)
    List<Disponibilidad> findAllConUsuario();

    // Borrado masivo directo en SQL (sin cargar entidades en memoria)
    @Modifying
    @Query("DELETE FROM Disponibilidad d WHERE d.usuario.id = :usuarioId")
    void deleteByUsuarioId(@Param("usuarioId") Long usuarioId);

    // Verifica existencia sin traer el objeto completo
    boolean existsByUsuarioIdAndDiaSemanaIgnoreCaseAndHora(Long usuarioId, String diaSemana, LocalTime hora);
}