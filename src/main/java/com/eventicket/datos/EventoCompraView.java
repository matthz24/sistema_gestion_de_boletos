package com.eventicket.datos;

import java.util.List;

/** Boletos de una compra agrupados por evento. */
public record EventoCompraView(
        String nombre,
        String fechaTexto,
        String venue,
        List<BoletoDetalleView> boletos) {
}
