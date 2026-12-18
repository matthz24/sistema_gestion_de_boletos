package com.eventicket.datos;

import java.math.BigDecimal;
import java.util.List;

/** Detalle completo de una compra del comprador (HU 11). */
public record CompraDetalleView(
        String codigoOrden,
        String fechaCompraTexto,
        BigDecimal total,
        String nombreComprador,
        String estadoPago,
        int cantidadBoletos,
        List<EventoCompraView> eventos) {
}
