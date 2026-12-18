package com.eventicket.datos;

/** Resultado de agrupar boletos vendidos: id del tipo de entrada (o del evento) y su total. */
public record ConteoVenta(Long id, Long total) {
}
