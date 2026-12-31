package com.villacrespo.back.dto;

import java.time.LocalDateTime;

public record RevisitaDTO(
        Long id,
        String piso,
        String letra,
        String estado,
        Boolean tocar,
        String observaciones,
        LocalDateTime ultimaFechaTrabajada,
        Long edificioId,
        String direccionEdificio
) {}