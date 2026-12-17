package com.eventicket.datos;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record CompraConfirmacionView(
        String codigoOrden,
        LocalDateTime fechaCompra,
        BigDecimal total,
        String nombreComprador,
        String correoComprador,
        List<BoletoCompraView> boletos) {
}
