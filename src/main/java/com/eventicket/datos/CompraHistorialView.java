package com.eventicket.datos;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CompraHistorialView(
        String codigoOrden,
        LocalDateTime fechaCompra,
        BigDecimal total,
        int cantidadBoletos,
        String eventos,
        String estadoPago) {
}