/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.eventicket.repository;

import com.eventicket.domain.Evento;
import com.eventicket.domain.EstadoRevisionEvento;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 *
 * @author matth
 */
@Repository
public interface EventoRepository extends JpaRepository<Evento, Long> {

    boolean existsByVenue_Id(Long venueId);

    // Se usa para impedir eliminar organizadores que ya tienen eventos.
    boolean existsByOrganizador_Id(Long organizadorId);

    // Eventos publicados actualmente (los cancelados se desactivan).
    long countByActivoTrue();

    // Todos los eventos de un organizador, incluidos los cancelados.
    @EntityGraph(attributePaths = "venue")
    List<Evento> findByOrganizador_IdOrderByFechaHoraAsc(Long organizadorId);

    // Eventos de un organizador para el panel de estadísticas (0 en eventoId = todos).
    @EntityGraph(attributePaths = {"venue", "tiposEntrada"})
    @Query("""
            SELECT DISTINCT e FROM Evento e
            WHERE e.organizador.id = :organizadorId
              AND (:eventoId = 0L OR e.id = :eventoId)
              AND e.fechaHora >= :desde
              AND e.fechaHora < :hasta
            ORDER BY e.fechaHora DESC
            """)
    List<Evento> buscarParaEstadisticas(@Param("organizadorId") Long organizadorId,
            @Param("eventoId") Long eventoId,
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta);

    // Selector de eventos del filtro administrativo.
    List<Evento> findAllByOrderByTituloAsc();

    void deleteByOrganizadorIsNullAndTituloIn(Collection<String> titulos);

    @EntityGraph(attributePaths = "venue")
    List<Evento> findByOrganizador_IdAndCanceladoFalseOrderByFechaHoraAsc(Long organizadorId);

    @Query("""
            SELECT DISTINCT e FROM Evento e
            LEFT JOIN FETCH e.organizador
            JOIN FETCH e.venue
            JOIN FETCH e.categoria
            LEFT JOIN FETCH e.tiposEntrada
            WHERE e.cancelado = false
              AND e.estadoRevision IN :estados
            ORDER BY e.fechaHora DESC
            """)
    List<Evento> buscarParaRevision(
            @Param("estados") Collection<EstadoRevisionEvento> estados);

    Optional<Evento> findByIdAndOrganizador_Id(Long id, Long organizadorId);

    // Consulta derivada: se usa para armar la lista de meses del filtro de fecha.
    List<Evento> findByActivoTrueOrderByFechaHoraAsc();

    @Query("""
            SELECT e FROM Evento e
            JOIN FETCH e.categoria c
            JOIN FETCH e.venue v
            WHERE e.activo = true
              AND e.fechaHora >= :desde
              AND e.fechaHora < :hasta
              AND (:categoriaId = 0L OR c.id = :categoriaId)
              AND (:venueId = 0L OR v.id = :venueId)
              AND (LOWER(e.titulo) LIKE :texto
                   OR LOWER(c.nombre) LIKE :texto
                   OR LOWER(v.nombre) LIKE :texto
                   OR LOWER(COALESCE(v.ciudad, '')) LIKE :texto)
            ORDER BY e.fechaHora ASC
            """)
    List<Evento> buscar(@Param("texto") String texto,
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta,
            @Param("categoriaId") Long categoriaId,
            @Param("venueId") Long venueId);

    @Query("""
            SELECT DISTINCT e FROM Evento e
            JOIN FETCH e.categoria
            JOIN FETCH e.venue
            LEFT JOIN FETCH e.tiposEntrada
            WHERE e.id = :id AND e.activo = true
            """)
    Optional<Evento> findActivoConEntradas(@Param("id") Long id);
}