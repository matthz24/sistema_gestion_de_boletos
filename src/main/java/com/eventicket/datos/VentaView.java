package com.eventicket.datos;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Una fila del listado global de ventas: una compra dentro de un evento. */
public record VentaView(
        String codigoOrden,
        LocalDateTime fechaCompra,
        String comprador,
        String evento,
        String organizador,
        long boletos,
        BigDecimal monto) {
}