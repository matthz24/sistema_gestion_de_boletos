package com.eventicket.datos;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Estadísticas de ventas de un evento para el panel del organizador (HU 17). */
public record EventoEstadisticaView(
        Long id,
        String titulo,
        LocalDateTime fechaHora,
        boolean cancelado,
        long vendidos,
        long disponibles,
        BigDecimal ingresos,
        List<CategoriaEstadisticaView> categorias) {
}
