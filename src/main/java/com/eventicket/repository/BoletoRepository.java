package com.eventicket.repository;

import com.eventicket.domain.Boleto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BoletoRepository extends JpaRepository<Boleto, Long> {

    boolean existsByCodigoQrAndCompra_Comprador_CorreoIgnoreCase(
            String codigoQr, String correo);
}
