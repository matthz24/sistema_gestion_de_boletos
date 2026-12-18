package com.eventicket.eventos;

import com.eventicket.service.CorreoService;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.HtmlUtils;

/** Avisa por correo a los compradores cuando un evento cambia o se cancela (HU 16). */
@Slf4j
@Component
@RequiredArgsConstructor
public class CorreoEventoListener {

    private static final DateTimeFormatter FECHA_EVENTO
            = DateTimeFormatter.ofPattern("dd MMM yyyy · h:mm a", Locale.forLanguageTag("es-CR"));

    private final CorreoService correoService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void notificar(EventoCambioEvent evento) {
        boolean cancelado = evento.tipo() == EventoCambioEvent.Tipo.CANCELADO;
        String asunto = (cancelado ? "Evento cancelado: " : "Cambios en tu evento: ")
                + evento.titulo() + " · EvenTicket";
        String contenido = construirContenido(evento, cancelado);

        for (String destinatario : evento.destinatarios()) {
            try {
                correoService.enviarCorreoHtml(destinatario, asunto, contenido);
            } catch (Exception e) {
                // Un correo fallido no debe impedir avisar a los demás ni revertir el cambio.
                log.error("No se pudo notificar a {} sobre el evento {}",
                        destinatario, evento.titulo(), e);
            }
        }
    }

    private String construirContenido(EventoCambioEvent evento, boolean cancelado) {
        String titulo = HtmlUtils.htmlEscape(evento.titulo());
        String cuerpo;
        if (cancelado) {
            cuerpo = "<p>Lamentamos informarte que el evento <strong>" + titulo
                    + "</strong> programado para el "
                    + HtmlUtils.htmlEscape(FECHA_EVENTO.format(evento.fechaHora()))
                    + " fue <strong>cancelado</strong> por el organizador.</p>"
                    + "<p>Comunícate con EvenTicket si necesitas más información sobre tu compra.</p>";
        } else {
            String lista = evento.cambios().stream()
                    .map(c -> "<li>" + HtmlUtils.htmlEscape(c) + "</li>")
                    .collect(Collectors.joining());
            cuerpo = "<p>El organizador actualizó el evento <strong>" + titulo
                    + "</strong>, del cual tienes boletos.</p>"
                    + "<p>Cambios realizados:</p><ul>" + lista + "</ul>"
                    + "<p>Datos actuales: " + HtmlUtils.htmlEscape(FECHA_EVENTO.format(evento.fechaHora()))
                    + " · " + HtmlUtils.htmlEscape(evento.venue()) + ".</p>";
        }
        return "<div style=\"font-family:Arial,sans-serif;color:#1a1f33;max-width:640px;margin:auto\">"
                + "<h2>" + (cancelado ? "Evento cancelado" : "Tu evento cambió") + "</h2>"
                + cuerpo
                + "<hr style=\"border:0;border-top:1px solid #e3e5f0;margin-top:28px\">"
                + "<p>EvenTicket · Eventos que conectan</p></div>";
    }
}