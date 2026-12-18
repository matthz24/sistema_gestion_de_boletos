package com.eventicket.eventos;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Se publica cuando un organizador modifica o cancela un evento con boletos vendidos.
 * Solo lleva datos simples porque se procesa después de cerrar la transacción.
 */
public record EventoCambioEvent(
        Tipo tipo,
        String titulo,
        LocalDateTime fechaHora,
        String venue,
        List<String> cambios,
        List<String> destinatarios) {

    public enum Tipo {
        MODIFICADO,
        CANCELADO
    }
}
