package com.villacrespo.back.dto;


public record UsuarioPublicaDTO(
        Long id,
        String usuario,
        String nombre,
        String apellido,
        boolean tieneCarrito,
        boolean tieneBanner,
        String numerotelefono
) {}