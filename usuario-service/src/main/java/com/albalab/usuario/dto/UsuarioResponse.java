package com.albalab.usuario.dto;

import java.time.Instant;

import com.albalab.usuario.model.Usuario;

public record UsuarioResponse(
        Long id,
        String email,
        String role,
        Instant fechaCreacion,
        String nombre
) {
    public UsuarioResponse(Long id, String email, String role, Instant fechaCreacion) {
        this(id, email, role, fechaCreacion, null);
    }

    public static UsuarioResponse from(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getEmail(),
                usuario.getRole(),
                usuario.getFechaCreacion(),
                usuario.getNombre()
        );
    }
}
