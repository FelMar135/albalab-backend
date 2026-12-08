package com.albalab.usuario.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import com.albalab.usuario.dto.ConfirmarRecuperacionRequest;
import com.albalab.usuario.model.Usuario;
import com.albalab.usuario.repository.UsuarioRepository;

class RecuperacionServiceTest {
    private static final String EMAIL = "usuario@albalab.cl";
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final EmailService correo = mock(EmailService.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final RecuperacionService servicio =
            new RecuperacionService(usuarios, encoder, correo, "secreto-local-para-pruebas");

    @Test
    void codigoDeOchoDigitosSoloFuncionaParaLaCuentaOriginalYUnaVez() {
        Usuario usuario = usuario(EMAIL);
        String codigo = prepararCodigo(usuario);
        Usuario otraCuenta = usuario("otra@albalab.cl");
        ReflectionTestUtils.setField(otraCuenta, "resetHash", usuario.getResetHash());
        ReflectionTestUtils.setField(otraCuenta, "resetExpira", usuario.getResetExpira());
        when(usuarios.buscarParaRecuperacion(otraCuenta.getEmail())).thenReturn(Optional.of(otraCuenta));

        assertThrows(ResponseStatusException.class, () -> servicio.confirmar(
                new ConfirmarRecuperacionRequest(otraCuenta.getEmail(), codigo, "Nueva1234")));
        assertEquals(1, otraCuenta.getResetIntentos());
        verifyNoInteractions(encoder);

        when(encoder.encode("Nueva1234")).thenReturn("nuevoHash");
        var request = new ConfirmarRecuperacionRequest(" USUARIO@ALBALAB.CL ", codigo, "Nueva1234");
        servicio.confirmar(request);
        assertEquals("nuevoHash", usuario.getPassword());
        assertNull(usuario.getResetHash());
        assertThrows(ResponseStatusException.class, () -> servicio.confirmar(request));
        verify(encoder, times(1)).encode(anyString());
    }

    @Test
    void cincoCodigosIncorrectosBloqueanInclusoElCodigoCorrecto() {
        Usuario usuario = usuario(EMAIL);
        String codigo = prepararCodigo(usuario);
        String incorrecto = codigo.equals("00000000") ? "00000001" : "00000000";
        var request = new ConfirmarRecuperacionRequest(EMAIL, incorrecto, "Nueva1234");

        for (int intento = 0; intento < 5; intento++) {
            assertThrows(ResponseStatusException.class, () -> servicio.confirmar(request));
        }
        assertEquals(5, usuario.getResetIntentos());
        assertThrows(ResponseStatusException.class, () -> servicio.confirmar(
                new ConfirmarRecuperacionRequest(EMAIL, codigo, "Nueva1234")));
        verifyNoInteractions(encoder);
    }

    @Test
    void codigoVencidoNoCambiaLaContrasenaNiConsumeIntentos() {
        Usuario usuario = usuario(EMAIL);
        String codigo = prepararCodigo(usuario);
        ReflectionTestUtils.setField(usuario, "resetExpira", Instant.now().minusSeconds(1));

        assertThrows(ResponseStatusException.class, () -> servicio.confirmar(
                new ConfirmarRecuperacionRequest(EMAIL, codigo, "Nueva1234")));
        assertEquals("hashActual", usuario.getPassword());
        assertEquals(0, usuario.getResetIntentos());
        verifyNoInteractions(encoder);
    }

    private Usuario usuario(String email) {
        var usuario = new Usuario();
        usuario.setId(1L);
        usuario.setEmail(email);
        usuario.setPassword("hashActual");
        return usuario;
    }

    private String prepararCodigo(Usuario usuario) {
        when(usuarios.findByEmailIgnoreCase(usuario.getEmail())).thenReturn(Optional.of(usuario));
        when(usuarios.buscarParaRecuperacion(usuario.getEmail())).thenReturn(Optional.of(usuario));
        when(usuarios.generarRecuperacion(eq(1L), eq(usuario.getEmail()), eq("hashActual"),
                anyString(), any(), any(), any(), eq(5))).thenAnswer(invocacion -> {
            ReflectionTestUtils.setField(usuario, "resetHash", invocacion.getArgument(3));
            ReflectionTestUtils.setField(usuario, "resetExpira", invocacion.getArgument(4));
            return 1;
        });

        servicio.solicitar(" Usuario@albalab.cl ");

        var mensaje = ArgumentCaptor.forClass(String.class);
        verify(correo).enviar(eq(usuario.getEmail()), anyString(), mensaje.capture());
        String codigo = mensaje.getValue().lines().reduce((anterior, ultima) -> ultima).orElseThrow();
        assertTrue(codigo.matches("[0-9]{8}"));
        assertEquals(64, usuario.getResetHash().length());
        assertFalse(mensaje.getValue().contains(usuario.getResetHash()));
        return codigo;
    }
}
