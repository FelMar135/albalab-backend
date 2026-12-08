package com.albalab.usuario.dto;

final class PoliticaContrasena {
    static final String LETRA_Y_NUMERO = "(?s)(?=.*\\p{L})(?=.*\\p{Nd}).*";
    static final String MENSAJE = "La contraseña debe incluir al menos una letra y un número.";

    private PoliticaContrasena() {}
}
