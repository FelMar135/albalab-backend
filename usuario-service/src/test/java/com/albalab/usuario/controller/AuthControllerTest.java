package com.albalab.usuario.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.albalab.usuario.dto.LoginRequest;
import com.albalab.usuario.dto.LoginResponse;
import com.albalab.usuario.dto.MensajeResponse;
import com.albalab.usuario.dto.RegistroRequest;
import com.albalab.usuario.service.RecuperacionService;
import com.albalab.usuario.service.UsuarioService;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioService usuarioService;

    @MockitoBean
    private RecuperacionService recuperacion;

    @Test
    void debeAceptarSolicitudSinConfirmarQueLaCuentaExiste() throws Exception {
        mockMvc.perform(post("/api/auth/recuperacion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"usuario@albalab.cl"}
                                """))
                .andExpect(status().isAccepted());
        verify(recuperacion).solicitar("usuario@albalab.cl");
    }

    @Test
    void debeResponder400CuandoElCodigoYaNoEsValido() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "El código venció"))
                .when(recuperacion).confirmar(any());
        mockMvc.perform(post("/api/auth/recuperacion/confirmar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"usuario@albalab.cl","codigo":"01234567","password":"Nueva1234"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("El código venció"));
    }

    @Test
    void debeRegistrarUsuario() throws Exception {
        when(usuarioService.registrar(any(RegistroRequest.class)))
                .thenReturn(new MensajeResponse("Usuario registrado con exito"));

        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"nuevo@albalab.cl","password":"Usuario1234"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Usuario registrado con exito"));
    }

    @Test
    void debeIniciarSesion() throws Exception {
        when(usuarioService.login(any(LoginRequest.class)))
                .thenReturn(new LoginResponse("ok", "token-de-prueba", "USER",
                        "usuario@albalab.cl", 28800));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"usuario@albalab.cl","password":"Usuario1234"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.token").value("token-de-prueba"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.email").value("usuario@albalab.cl"));
    }

    @Test
    void debeRechazarLoginConDatosInvalidos() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"no-es-email","password":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Datos invalidos"))
                .andExpect(jsonPath("$.errores").isArray());
    }
}
