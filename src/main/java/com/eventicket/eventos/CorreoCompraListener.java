package com.eventicket.eventos;

import com.eventicket.datos.BoletoCompraView;
import com.eventicket.datos.CompraConfirmacionView;
import com.eventicket.service.CorreoService;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.HtmlUtils;

@Slf4j
@Component
@RequiredArgsConstructor
public class CorreoCompraListener {

    private static final DateTimeFormatter FECHA_COMPRA =
            DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm", Locale.forLanguageTag("es-CR"));
    private static final DateTimeFormatter FECHA_EVENTO =
            DateTimeFormatter.ofPattern("dd MMM yyyy · h:mm a", Locale.forLanguageTag("es-CR"));

    private final CorreoService correoService;

    @Value("${eventicket.url}")
    private String urlBase;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void enviarConfirmacion(CompraConfirmadaEvent evento) {
        CompraConfirmacionView compra = evento.compra();
        try {
            String filasBoletos = compra.boletos().stream()
                    .map(this::filaBoleto)
                    .collect(Collectors.joining());
            String enlace = urlBase.replaceAll("/+$", "")
                    + "/compras/confirmacion/" + compra.codigoOrden();

            String contenido = """
                    <div style="font-family:Arial,sans-serif;color:#1a1f33;max-width:640px;margin:auto">
                      <h2>¡Tu compra fue confirmada!</h2>
                      <p>Hola %s:</p>
                      <p>Tu orden de EvenTicket se procesó correctamente. Aquí tienes el resumen:</p>
                      <table style="width:100%%;border-collapse:collapse;margin:20px 0">
                        <tr><td style="padding:8px;border-bottom:1px solid #e3e5f0">Orden</td>
                            <td style="padding:8px;border-bottom:1px solid #e3e5f0"><strong>%s</strong></td></tr>
                        <tr><td style="padding:8px;border-bottom:1px solid #e3e5f0">Fecha de compra</td>
                            <td style="padding:8px;border-bottom:1px solid #e3e5f0">%s</td></tr>
                        <tr><td style="padding:8px;border-bottom:1px solid #e3e5f0">Total</td>
                            <td style="padding:8px;border-bottom:1px solid #e3e5f0"><strong>%s</strong></td></tr>
                      </table>
                      <h3>Tus boletos</h3>
                      <ul style="padding-left:20px">%s</ul>
                      <p style="margin:26px 0">
                        <a href="%s" style="display:inline-block;padding:12px 20px;border-radius:8px;
                           background:#5c57e8;color:#fff;text-decoration:none;font-weight:bold">
                          Ver mis boletos y códigos QR
                        </a>
                      </p>
                      <p>Ingresa a tu cuenta para consultar los códigos QR y preséntalos en la entrada.</p>
                      <hr style="border:0;border-top:1px solid #e3e5f0;margin-top:28px">
                      <p>EvenTicket · Eventos que conectan</p>
                    </div>
                    """.formatted(
                    HtmlUtils.htmlEscape(compra.nombreComprador()),
                    HtmlUtils.htmlEscape(compra.codigoOrden()),
                    HtmlUtils.htmlEscape(FECHA_COMPRA.format(compra.fechaCompra())),
                    HtmlUtils.htmlEscape(NumberFormat
                            .getCurrencyInstance(Locale.forLanguageTag("es-CR"))
                            .format(compra.total())),
                    filasBoletos,
                    HtmlUtils.htmlEscape(enlace));

            correoService.enviarCorreoHtml(
                    compra.correoComprador(),
                    "Confirmación de compra " + compra.codigoOrden() + " · EvenTicket",
                    contenido);
        } catch (Exception e) {
            // La compra y sus boletos ya están guardados; el correo no debe revertirlos.
            log.error("No se pudo enviar la confirmación de la orden {} a {}",
                    compra.codigoOrden(), compra.correoComprador(), e);
        }
    }

    private String filaBoleto(BoletoCompraView boleto) {
        return "<li style=\"margin-bottom:14px\"><strong>"
                + HtmlUtils.htmlEscape(boleto.eventoNombre()) + "</strong><br>"
                + HtmlUtils.htmlEscape(boleto.tipoEntradaNombre()) + " · "
                + HtmlUtils.htmlEscape(FECHA_EVENTO.format(boleto.fechaEvento())) + " · "
                + HtmlUtils.htmlEscape(boleto.venueNombre()) + "<br>Código: <strong>"
                + HtmlUtils.htmlEscape(boleto.codigo()) + "</strong></li>";
    }
}
