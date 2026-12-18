package com.eventicket.service;

import com.eventicket.domain.RolUsuario;
import com.eventicket.domain.Usuario;
import com.eventicket.repository.CompraRepository;
import com.eventicket.repository.EventoRepository;
import com.eventicket.repository.SolicitudOrganizadorRepository;
import com.eventicket.repository.TokenRecuperacionRepository;
import com.eventicket.repository.UsuarioRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Gestión de usuarios por parte del administrador (HU 22). */
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final CompraRepository compraRepository;
    private final EventoRepository eventoRepository;
    private final SolicitudOrganizadorRepository solicitudRepository;
    private final TokenRecuperacionRepository tokenRepository;
    private final SesionService sesionService;

    @Transactional(readOnly = true)
    public List<Usuario> listar() {
        return usuarioRepository.findAllByOrderByFechaRegistroDesc();
    }

    @Transactional
    public void activar(Long id) {
        Usuario usuario = buscar(id);
        if (usuario.isActivo()) {
            throw new IllegalStateException("El usuario ya está activo.");
        }
        usuario.setActivo(true);
    }

    @Transactional
    public void desactivar(Long id, String correoAdministrador) {
        Usuario usuario = buscar(id);
        validarNoEsUnoMismo(usuario, correoAdministrador, "desactivar");
        if (!usuario.isActivo()) {
            throw new IllegalStateException("El usuario ya está inactivo.");
        }
        validarNoEsUltimoAdministrador(usuario, "desactivar");
        usuario.setActivo(false);
        // Si tenía una sesión abierta, pierde el acceso de inmediato.
        sesionService.expirarSesiones(usuario.getCorreo());
    }

    @Transactional
    public void eliminar(Long id, String correoAdministrador) {
        Usuario usuario = buscar(id);
        validarNoEsUnoMismo(usuario, correoAdministrador, "eliminar");
        validarNoEsUltimoAdministrador(usuario, "eliminar");
        if (compraRepository.existsByComprador_Id(id)) {
            throw new IllegalStateException(
                    "No se puede eliminar a este usuario porque tiene compras registradas. "
                    + "Puedes desactivarlo para bloquear su acceso.");
        }
        if (eventoRepository.existsByOrganizador_Id(id)) {
            throw new IllegalStateException(
                    "No se puede eliminar a este usuario porque tiene eventos creados. "
                    + "Puedes desactivarlo para bloquear su acceso.");
        }
        tokenRepository.deleteByUsuario(usuario);
        solicitudRepository.deleteByCorreoIgnoreCase(usuario.getCorreo());
        String correo = usuario.getCorreo();
        usuarioRepository.delete(usuario);
        sesionService.expirarSesiones(correo);
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el usuario."));
    }

    private void validarNoEsUnoMismo(Usuario usuario, String correoAdministrador, String accion) {
        if (usuario.getCorreo().equalsIgnoreCase(correoAdministrador)) {
            throw new IllegalStateException("No puedes " + accion + " tu propia cuenta.");
        }
    }

    private void validarNoEsUltimoAdministrador(Usuario usuario, String accion) {
        if (usuario.getRol() == RolUsuario.ADMINISTRADOR && usuario.isActivo()
                && usuarioRepository.countByRolAndActivoTrue(RolUsuario.ADMINISTRADOR) <= 1) {
            throw new IllegalStateException(
                    "No puedes " + accion + " al único administrador activo.");
        }
    }
}