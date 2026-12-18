package com.eventicket.datos;

import java.math.BigDecimal;
import java.util.List;

/** Datos del panel global del administrador (HU 20). */
public record PanelGlobalView(
        long totalVentas,
        long boletosVendidos,
        BigDecimal ingresos,
        long eventosActivos,
        long organizadoresAprobados,
        List<VentaView> ventas) {
}
