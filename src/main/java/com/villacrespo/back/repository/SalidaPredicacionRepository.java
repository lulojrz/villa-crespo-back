package com.villacrespo.back.repository;

import com.villacrespo.back.model.SalidaPredicacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface SalidaPredicacionRepository extends JpaRepository<SalidaPredicacion, Long> {
    // Trae la próxima salida (o todas las próximas) que conduce un usuario, ordenada por fecha y hora
    List<SalidaPredicacion> findByConductorIdAndFechaGreaterThanEqualOrderByFechaAscHoraAsc(
            Long conductorId,
            LocalDate fecha
    );
}
