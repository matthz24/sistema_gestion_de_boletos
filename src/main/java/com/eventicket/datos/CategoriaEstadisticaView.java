package com.eventicket.datos;

import java.math.BigDecimal;

/** Desglose de ventas de una categoría de boleto dentro de un evento. */
public record CategoriaEstadisticaView(
        String nombre,
        BigDecimal precio,
        long vendidos,
        long disponibles,
        BigDecimal ingresos) {
}