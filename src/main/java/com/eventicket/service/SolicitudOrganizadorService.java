package com.eventicket.service;

import com.eventicket.domain.EstadoSolicitud;
import com.eventicket.domain.RolUsuario;
import com.eventicket.domain.SolicitudOrganizador;
import com.eventicket.domain.Usuario;
import com.eventicket.repository.SolicitudOrganizadorRepository;
import com.eventicket.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SolicitudOrganizadorService {

    private final SolicitudOrganizadorRepository solicitudRepository;
    private final UsuarioRepository usuarioRepository;
    private final CorreoService correoService;

    // Registra la solicitud como pendiente para que la revise administración.
    @Transactional
    public void save(SolicitudOrganizador solicitud, String correoCuenta) {
        String correo = correoCuenta.trim().toLowerCase(Locale.ROOT);
        if (solicitudRepository.existsByCorreoIgnoreCase(correo)) {
            throw new IllegalArgumentException("Ya hay una solicitud registrada con ese correo.");
        }

        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la cuenta de comprador asociada a esta solicitud."
                ));

        // El formulario crea una solicitud nueva; nunca modifica una existente.
        solicitud.setId(null);
        solicitud.setCorreo(correo);
        solicitud.setUsuario(usuario);
        solicitud.setNombreOrganizacion(solicitud.getNombreOrganizacion().trim());
        solicitud.setNombreContacto(solicitud.getNombreContacto().trim());
        solicitud.setTelefono(solicitud.getTelefono() == null ? null : solicitud.getTelefono().trim());
        solicitud.setIdentificacionLegal(solicitud.getIdentificacionLegal().trim());
        solicitud.setSitioWeb(solicitud.getSitioWeb() == null || solicitud.getSitioWeb().isBlank()
                ? null : solicitud.getSitioWeb().trim());
        solicitud.setTipoEventos(solicitud.getTipoEventos().trim());
        solicitud.setEstado(EstadoSolicitud.PENDIENTE);
        solicitud.setFechaSolicitud(LocalDateTime.now());
        solicitud.setMotivoRechazo(null);
        solicitudRepository.save(solicitud);
    }

    @Transactional(readOnly = true)
    public List<SolicitudOrganizador> getSolicitudesPendientes() {
        return solicitudRepository.findByEstadoOrderByFechaSolicitudAsc(EstadoSolicitud.PENDIENTE);
    }

    @Transactional(readOnly = true)
    public long getTotalSolicitudes(EstadoSolicitud estado) {
        return solicitudRepository.countByEstado(estado);
    }

    @Transactional
    public void aprobar(Long idSolicitud) {
        SolicitudOrganizador solicitud = getSolicitudPendiente(idSolicitud);
        Usuario usuario = solicitud.getUsuario();

        // Vincula solicitudes antiguas por correo si la cuenta ya existe.
        if (usuario == null) {
            usuario = usuarioRepository.findByCorreoIgnoreCase(solicitud.getCorreo())
                    .orElseThrow(() -> new IllegalStateException(
                            "No existe una cuenta con el correo de esta solicitud."
                    ));
            solicitud.setUsuario(usuario);
        }

        if (!usuario.isActivo()) {
            throw new IllegalStateException("La cuenta del solicitante está desactivada.");
        }
        if (usuario.getRol() == RolUsuario.ADMINISTRADOR) {
            throw new IllegalStateException("La cuenta ya tiene rol de administrador.");
        }

        usuario.setRol(RolUsuario.ORGANIZADOR);
        usuario.setAprobado(true);
        solicitud.setEstado(EstadoSolicitud.APROBADA);
        solicitud.setMotivoRechazo(null);
        enviarNotificacion(solicitud.getCorreo(),
                "Solicitud de organizador aprobada",
                "<p>Tu solicitud fue aprobada. Cierra sesión e inicia nuevamente "
                + "para acceder a las funciones de organizador.</p>");
    }

    @Transactional
    public void rechazar(Long idSolicitud, String motivoRechazo) {
        SolicitudOrganizador solicitud = getSolicitudPendiente(idSolicitud);
        solicitud.setEstado(EstadoSolicitud.RECHAZADA);
        solicitud.setMotivoRechazo(motivoRechazo == null || motivoRechazo.isBlank()
                ? null : motivoRechazo.trim());
        enviarNotificacion(solicitud.getCorreo(),
                "Solicitud de organizador rechazada",
                "<p>Tu solicitud de organizador fue rechazada. "
                + "Puedes comunicarte con EvenTicket si necesitas más información.</p>");
    }

    private void enviarNotificacion(String correo, String asunto, String contenido) {
        try {
            correoService.enviarCorreoHtml(correo, asunto, contenido);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "No se pudo enviar la notificación. Verifica la configuración del correo.", e
            );
        }
    }

    private SolicitudOrganizador getSolicitudPendiente(Long idSolicitud) {
        SolicitudOrganizador solicitud = solicitudRepository.findById(idSolicitud)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró esa solicitud."));
        if (solicitud.getEstado() != EstadoSolicitud.PENDIENTE) {
            throw new IllegalStateException("Esa solicitud ya había sido revisada.");
        }
        return solicitud;
    }
}
