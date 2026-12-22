package com.villacrespo.back.dto;

import java.time.LocalDateTime;

public record ManzanaResumenDTO(
        Long id,
        String nombre,
        String calleNorte,
        String calleSur,
        String calleEste,
        String calleOeste,
        LocalDateTime ultimaFechaTrabajada,
        Boolean completada,
        Long cantidadEdificios
) {}