package com.albalab.usuario.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.albalab.usuario.config.SecurityConfig;
import com.albalab.usuario.dto.ActualizarUsuarioRequest;
import com.albalab.usuario.dto.ActualizarPerfilRequest;
import com.albalab.usuario.dto.CambiarRolRequest;
import com.albalab.usuario.dto.UsuarioResponse;
import com.albalab.usuario.service.UsuarioService;

@WebMvcTest(UsuarioController.class)
@AutoConfigureMockMvc
@Import(SecurityConfig.class)
class UsuarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioService usuarioService;

    private final UsuarioResponse usuario = new UsuarioResponse(
            1L, "usuario@albalab.cl", "USER", Instant.parse("2026-01-01T00:00:00Z"));

    @Test
    void debeListarUsuarios() throws Exception {
        when(usuarioService.listar()).thenReturn(List.of(usuario));

        mockMvc.perform(get("/api/usuarios").with(sesion("SOPORTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].email").value("usuario@albalab.cl"));
    }

    @Test
    void debeObtenerPerfilDesdeElJwt() throws Exception {
        when(usuarioService.obtenerPorEmail("usuario@albalab.cl")).thenReturn(usuario);
        mockMvc.perform(get("/api/usuarios/me").with(sesion("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("usuario@albalab.cl"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void debeEditarPerfilSoloParaElIdDelJwt() throws Exception {
        var perfil = new UsuarioResponse(1L, usuario.email(), "USER", usuario.fechaCreacion(), "Ana");
        when(usuarioService.actualizarPerfil(1L, new ActualizarPerfilRequest("Ana"))).thenReturn(perfil);
        mockMvc.perform(put("/api/usuarios/me").with(sesion("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Ana","id":2,"role":"ADMIN"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Ana"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void debeObtenerUsuarioPorId() throws Exception {
        when(usuarioService.obtener(1L)).thenReturn(usuario);

        mockMvc.perform(get("/api/usuarios/{id}", 1L).with(sesion("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L));
    }

    @Test
    void debeActualizarUsuario() throws Exception {
        when(usuarioService.actualizar(eq(1L), any(ActualizarUsuarioRequest.class)))
                .thenReturn(usuario);

        mockMvc.perform(put("/api/usuarios/{id}", 1L).with(sesion("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"usuario@albalab.cl","password":"Nueva1234"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("usuario@albalab.cl"));
    }

    @Test
    void debeEliminarUsuario() throws Exception {
        doNothing().when(usuarioService).eliminar(1L);

        mockMvc.perform(delete("/api/usuarios/{id}", 1L).with(sesion("ADMIN")))
                .andExpect(status().isNoContent());

        verify(usuarioService).eliminar(1L);
    }

    @Test
    void debeRestringirLaConsultaDeCuentas() throws Exception {
        mockMvc.perform(get("/api/usuarios").with(sesion("CATALOGO")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/usuarios").with(sesion("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void soloAdminPuedeAsignarRoles() throws Exception {
        var request = new CambiarRolRequest(CambiarRolRequest.Rol.CATALOGO);
        var cuenta = new UsuarioResponse(1L, usuario.email(), "CATALOGO", usuario.fechaCreacion());
        when(usuarioService.cambiarRol(1L, request)).thenReturn(cuenta);
        String cuerpo = """
                {"rol":"CATALOGO"}
                """;
        mockMvc.perform(put("/api/usuarios/1/rol").with(sesion("SOPORTE"))
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/usuarios/1/rol").with(sesion("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("CATALOGO"));
    }

    private RequestPostProcessor sesion(String rol) {
        return jwt().jwt(token -> token.subject(usuario.email()).claim("usuarioId", 1L))
                .authorities(new SimpleGrantedAuthority("SCOPE_" + rol));
    }
}
