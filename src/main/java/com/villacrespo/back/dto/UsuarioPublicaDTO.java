package com.villacrespo.back.dto;


public record UsuarioPublicaDTO(
        Long id,
        String usuario,
        String nombre,
        String apellido,
        String privilegio
) {}