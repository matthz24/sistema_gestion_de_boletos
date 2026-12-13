/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.eventicket.service;
import com.eventicket.domain.TokenRecuperacion;
import com.eventicket.domain.Usuario;
import com.eventicket.repository.TokenRecuperacionRepository;
import com.eventicket.repository.UsuarioRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
/**
 *Clase para recupear contraseña con enlace de un solo uso, genera un token 
 * @author josem
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecuperarService {
    
    
    // El enlace vence a los 30 minutos de emitirse
    private static final int MINUTOS_EXPIRA = 30;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final UsuarioRepository usuarioRepository;
    private final TokenRecuperacionRepository tokenRepository;
    private final CorreoService correoService;
    private final PasswordEncoder passwordEncoder;

    // URL base del servidor, definida en application.properties
    @Value("${eventicket.url}")
    private String servidor;

    @Transactional
    public void solicitarRecuperacion(String correo) {
        String limpio = correo == null ? "" : correo.trim().toLowerCase(Locale.ROOT);
        Optional<Usuario> usuarioOpt = usuarioRepository.findByCorreoIgnoreCase(limpio);

        // Si no existe la cuenta no se avisa: mismo comportamiento que si sí existe
        if (usuarioOpt.isEmpty()) {
            log.info("Solicitud de recuperación con correo inexistente: {}", limpio);
            return;
        }

        Usuario usuario = usuarioOpt.get();

        // Invalida los tokens que el usuario tuviera abiertos
        List<TokenRecuperacion> anteriores = tokenRepository.findByUsuarioAndUsadoFalse(usuario);
        anteriores.forEach(t -> t.setUsado(true));
        tokenRepository.saveAll(anteriores);

        // Se genera el token plano (32 bytes) y solo se guarda su hash SHA-256
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        String tokenPlano = HexFormat.of().formatHex(bytes);

        TokenRecuperacion token = new TokenRecuperacion();
        token.setTokenHash(sha256(tokenPlano));
        token.setUsuario(usuario);
        token.setExpiraEn(LocalDateTime.now().plusMinutes(MINUTOS_EXPIRA));
        token.setUsado(false);
        tokenRepository.save(token);

        enviarCorreo(usuario, tokenPlano);
    }

    // Vacío si el token no existe, ya se usó o venció
    public Optional<TokenRecuperacion> validarToken(String tokenPlano) {
        if (tokenPlano == null || tokenPlano.isBlank()) {
            return Optional.empty();
        }
        return tokenRepository.findByTokenHash(sha256(tokenPlano.trim()))
                .filter(t -> t.esVigente(LocalDateTime.now()));
    }

    @Transactional
    public boolean restablecer(String tokenPlano, String nuevaContrasena) {
        Optional<TokenRecuperacion> tokenOpt = validarToken(tokenPlano);
        if (tokenOpt.isEmpty()) {
            return false;
        }

        TokenRecuperacion token = tokenOpt.get();
        Usuario usuario = token.getUsuario();

        usuario.setContrasena(passwordEncoder.encode(nuevaContrasena));
        usuarioRepository.save(usuario);

        // El token queda usado y se invalida cualquier otro abierto del usuario
        token.setUsado(true);
        tokenRepository.save(token);
        List<TokenRecuperacion> otros = tokenRepository.findByUsuarioAndUsadoFalse(usuario);
        otros.forEach(t -> t.setUsado(true));
        tokenRepository.saveAll(otros);

        return true;
    }

    private void enviarCorreo(Usuario usuario, String tokenPlano) {
        String enlace = servidor + "/auth/restablecer/" + tokenPlano;
        String mensaje = """
                <h2>Recupera tu contraseña</h2>
                <p>Hola %s:</p>
                <p>Recibimos una solicitud para restablecer la contraseña de tu cuenta EvenTicket.</p>
                <p>Haz clic en el siguiente enlace para crear una nueva contraseña
                (válido durante %d minutos):</p>
                <p><a href="%s">Restablecer mi contraseña</a></p>
                <p>Si no pediste este cambio, ignora este correo; tu contraseña no cambiará.</p>
                <hr>
                <p>EvenTicket · Eventos que conectan</p>
                """.formatted(usuario.getNombreCompleto(), MINUTOS_EXPIRA, enlace);

        try {
            correoService.enviarCorreoHtml(usuario.getCorreo(),
                    "Recupera tu contraseña de EvenTicket", mensaje);
        } catch (Exception e) {
            // No se revela el fallo al usuario; queda registrado en el log
            log.error("No se pudo enviar el correo de recuperación a {}", usuario.getCorreo(), e);
        }
    }

    // SHA-256 en hexadecimal: 64 caracteres, igual que la columna token_hash
    private String sha256(String texto) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
