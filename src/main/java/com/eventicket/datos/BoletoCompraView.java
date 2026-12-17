package com.eventicket.datos;

import java.time.LocalDateTime;

public record BoletoCompraView(
        String codigo,
        String codigoQr,
        String eventoNombre,
        String tipoEntradaNombre,
        LocalDateTime fechaEvento,
        String venueNombre) {
}
