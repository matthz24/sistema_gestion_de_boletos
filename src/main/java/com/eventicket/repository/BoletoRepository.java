package com.eventicket.repository;

import com.eventicket.datos.ConteoVenta;
import com.eventicket.domain.Boleto;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BoletoRepository extends JpaRepository<Boleto, Long> {

    boolean existsByCodigoQrAndCompra_Comprador_CorreoIgnoreCase(
            String codigoQr, String correo);

    // Boletos vendidos por categoría de entrada, para un conjunto de eventos.
    @Query("""
            SELECT new com.eventicket.datos.ConteoVenta(t.id, COUNT(b))
            FROM Boleto b JOIN b.tipoEntrada t
            WHERE t.evento.id IN :eventoIds
            GROUP BY t.id
            """)
    List<ConteoVenta> contarPorTipoEntrada(@Param("eventoIds") Collection<Long> eventoIds);

    // Boletos vendidos por evento de un organizador (columna "vendidos" de Mis eventos).
    @Query("""
            SELECT new com.eventicket.datos.ConteoVenta(e.id, COUNT(b))
            FROM Boleto b JOIN b.tipoEntrada t JOIN t.evento e
            WHERE e.organizador.id = :organizadorId
            GROUP BY e.id
            """)
    List<ConteoVenta> contarPorEventoDelOrganizador(@Param("organizadorId") Long organizadorId);

    // Cantidad de boletos vendidos de un evento.
    @Query("""
            SELECT COUNT(b) FROM Boleto b
            WHERE b.tipoEntrada.evento.id = :eventoId
            """)
    long contarPorEvento(@Param("eventoId") Long eventoId);

    // Correos distintos de quienes compraron boletos de un evento.
    @Query("""
            SELECT DISTINCT b.compra.comprador.correo FROM Boleto b
            WHERE b.tipoEntrada.evento.id = :eventoId
            """)
    List<String> correosCompradoresDelEvento(@Param("eventoId") Long eventoId);

    // Ventas globales con filtros; 0 en organizador/evento significa "todos".
    @Query("""
            SELECT b FROM Boleto b
            JOIN FETCH b.compra c
            JOIN FETCH c.comprador
            JOIN FETCH b.tipoEntrada t
            JOIN FETCH t.evento e
            LEFT JOIN FETCH e.organizador o
            WHERE (:organizadorId = 0L OR o.id = :organizadorId)
              AND (:eventoId = 0L OR e.id = :eventoId)
              AND c.fechaCompra >= :desde
              AND c.fechaCompra < :hasta
            ORDER BY c.fechaCompra DESC, b.id ASC
            """)
    List<Boleto> buscarVentas(@Param("organizadorId") Long organizadorId,
            @Param("eventoId") Long eventoId,
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta);
}