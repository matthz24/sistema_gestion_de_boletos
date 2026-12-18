package com.eventicket.datos;
 
/** Boleto mostrado en la pantalla de detalle de compra. */
public record BoletoDetalleView(
        String codigo,
        String codigoQr,
        String categoria,
        String descripcion,
        int color) {
}
 