package com.eventicket.repository;

import com.eventicket.domain.Compra;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompraRepository extends JpaRepository<Compra, Long> {

    @EntityGraph(attributePaths = {
        "boletos",
        "boletos.tipoEntrada",
        "boletos.tipoEntrada.evento",
        "boletos.tipoEntrada.evento.venue"
    })
    Optional<Compra> findByCodigoOrdenAndComprador_Id(String codigoOrden, Long compradorId);

    @EntityGraph(attributePaths = {
        "boletos",
        "boletos.tipoEntrada",
        "boletos.tipoEntrada.evento"
    })
    List<Compra> findByComprador_IdOrderByFechaCompraDesc(Long compradorId);

    // Se usa para impedir eliminar usuarios que ya tienen compras.
    boolean existsByComprador_Id(Long compradorId);
}
