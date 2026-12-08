package com.albalab.usuario.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.albalab.usuario.dto.ConfirmarRecuperacionRequest;
import com.albalab.usuario.model.Usuario;
import com.albalab.usuario.repository.UsuarioRepository;

@Service
public class RecuperacionService {
    private static final Logger LOG = LoggerFactory.getLogger(RecuperacionService.class);
    private static final Duration VIGENCIA = Duration.ofMinutes(15);
    private static final int MAX_INTENTOS = 5;
    private final SecureRandom random = new SecureRandom();
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final EmailService emailService;
    private final SecretKeySpec clave;

    public RecuperacionService(UsuarioRepository usuarios, PasswordEncoder encoder, EmailService emailService,
                               @Value("${jwt.secret}") String secreto) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.emailService = emailService;
        this.clave = new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Async
    public void solicitar(String email) {
        usuarios.findByEmailIgnoreCase(normalizarEmail(email)).ifPresent(this::enviarCodigo);
    }

    private void enviarCodigo(Usuario usuario) {
        String codigo = String.format(Locale.ROOT, "%08d", random.nextInt(100_000_000));
        Instant ahora = Instant.now();
        Instant expira = ahora.plus(VIGENCIA);
        Instant limite = expira.minusSeconds(60);
        if (usuarios.generarRecuperacion(usuario.getId(), usuario.getEmail(), usuario.getPassword(),
                hash(normalizarEmail(usuario.getEmail()), codigo), expira, ahora, limite, MAX_INTENTOS) == 0) {
            return;
        }

        try {
            emailService.enviar(usuario.getEmail(), "AlbaLab - Recuperar contraseña",
                    "Copia este código en AlbaLab para cambiar tu contraseña. Vence en 15 minutos.\n\n" + codigo);
        } catch (MailException ex) {
            LOG.warn("No se pudo enviar un correo de recuperación. Revisa la configuración SMTP.");
        }
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public void confirmar(ConfirmarRecuperacionRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La contraseña es demasiado larga. Prueba con menos caracteres.");
        }
        String email = normalizarEmail(request.email());
        Usuario usuario = usuarios.buscarParaRecuperacion(email).orElseThrow(this::codigoInvalido);
        String esperado = usuario.getResetHash();
        if (esperado == null || usuario.getResetExpira() == null ||
                !usuario.getResetExpira().isAfter(Instant.now()) || usuario.getResetIntentos() >= MAX_INTENTOS) {
            throw codigoInvalido();
        }
        if (!MessageDigest.isEqual(esperado.getBytes(StandardCharsets.US_ASCII),
                hash(email, request.codigo()).getBytes(StandardCharsets.US_ASCII))) {
            usuario.registrarIntentoRecuperacion();
            throw codigoInvalido();
        }
        usuario.completarRecuperacion(encoder.encode(request.password()));
    }

    private ResponseStatusException codigoInvalido() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "El código es inválido, ya se usó, venció o alcanzó el límite de intentos");
    }

    private String normalizarEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private String hash(String email, String codigo) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(clave);
            return HexFormat.of().formatHex(mac.doFinal(
                    ("albalab-recuperacion\n" + email + "\n" + codigo).getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
