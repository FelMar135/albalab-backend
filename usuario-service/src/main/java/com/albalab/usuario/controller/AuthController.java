package com.albalab.usuario.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.albalab.usuario.dto.LoginRequest;
import com.albalab.usuario.dto.ConfirmarRecuperacionRequest;
import com.albalab.usuario.dto.SolicitarRecuperacionRequest;
import com.albalab.usuario.service.RecuperacionService;
import com.albalab.usuario.dto.LoginResponse;
import com.albalab.usuario.dto.MensajeResponse;
import com.albalab.usuario.dto.RegistroRequest;
import com.albalab.usuario.service.UsuarioService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioService usuarioService;

    private final RecuperacionService recuperacion;

    public AuthController(UsuarioService usuarioService, RecuperacionService recuperacion) {
        this.usuarioService = usuarioService;
        this.recuperacion = recuperacion;
    }

    @PostMapping("/recuperacion")
    public ResponseEntity<MensajeResponse> solicitarRecuperacion(@Valid @RequestBody SolicitarRecuperacionRequest request) {
        recuperacion.solicitar(request.email());
        return ResponseEntity.accepted().body(new MensajeResponse("Si existe una cuenta, recibirás un código por correo."));
    }

    @PostMapping("/recuperacion/confirmar")
    public ResponseEntity<Void> confirmarRecuperacion(@Valid @RequestBody ConfirmarRecuperacionRequest request) {
        recuperacion.confirmar(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/registro")
    public ResponseEntity<MensajeResponse> registrar(@Valid @RequestBody RegistroRequest request) {
        return ResponseEntity.ok(usuarioService.registrar(request));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(usuarioService.login(request));
    }
}
