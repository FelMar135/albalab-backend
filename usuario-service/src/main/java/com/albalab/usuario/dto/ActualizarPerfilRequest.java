package com.albalab.usuario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ActualizarPerfilRequest(
        @NotBlank(message = "Escribe tu nombre")
        @Size(max = 80, message = "El nombre no puede superar los 80 caracteres")
        String nombre
) {}
