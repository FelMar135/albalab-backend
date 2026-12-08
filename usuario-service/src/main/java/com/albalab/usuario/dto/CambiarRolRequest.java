package com.albalab.usuario.dto;

import jakarta.validation.constraints.NotNull;

public record CambiarRolRequest(@NotNull Rol rol) {
    public enum Rol {
        USER, CATALOGO, SOPORTE
    }
}
