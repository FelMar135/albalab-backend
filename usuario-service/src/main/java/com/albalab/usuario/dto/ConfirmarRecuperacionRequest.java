package com.albalab.usuario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ConfirmarRecuperacionRequest(
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Pattern(regexp = "[0-9]{8}") String codigo,
        @NotBlank @Size(min = 8, max = 72)
        @Pattern(regexp = PoliticaContrasena.LETRA_Y_NUMERO, message = PoliticaContrasena.MENSAJE) String password
) {}
