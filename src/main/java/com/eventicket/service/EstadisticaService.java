package com.eventicket.service;

import com.eventicket.datos.CategoriaEstadisticaView;
import com.eventicket.datos.ConteoVenta;
import com.eventicket.datos.EventoEstadisticaView;
import com.eventicket.datos.OpcionView;
import com.eventicket.datos.PanelGlobalView;
import com.eventicket.datos.VentaView;
import com.eventicket.domain.Boleto;
import com.eventicket.domain.Evento;
import com.eventicket.domain.RolUsuario;
import com.eventicket.domain.TipoEntrada;
import com.eventicket.domain.Usuario;
import com.eventicket.repository.BoletoRepository;
import com.eventicket.repository.EventoRepository;
import com.eventicket.repository.UsuarioRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Estadísticas de ventas: panel del organizador (HU 17) y panel global del
 * administrador (HU 20). Los ingresos se calculan con el precio de los boletos
 * vendidos (no incluyen el cargo por servicio de la compra).
 */
@Service
@RequiredArgsConstructor
public class EstadisticaService {

    private static final LocalDateTime SIN_LIMITE_INFERIOR = LocalDateTime.of(1970, 1, 1, 0, 0);
    private static final LocalDateTime SIN_LIMITE_SUPERIOR = LocalDateTime.of(2999, 12, 31, 0, 0);

    private final EventoRepository eventoRepository;
    private final BoletoRepository boletoRepository;
    private final UsuarioRepository usuarioRepository;

    // ---------------------------------------------------------------- HU 17

    @Transactional(readOnly = true)
    public List<EventoEstadisticaView> estadisticasOrganizador(String correo, Long eventoId,
            LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        Usuario organizador = buscarUsuario(correo);
        // La consulta siempre filtra por organizador: nunca aparecen eventos ajenos.
        List<Evento> eventos = eventoRepository.buscarParaEstadisticas(
                organizador.getId(), eventoId == null ? 0L : eventoId,
                inicio(desde), fin(hasta));
        if (eventos.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> vendidosPorTipo = new HashMap<>();
        for (ConteoVenta conteo : boletoRepository.contarPorTipoEntrada(
                eventos.stream().map(Evento::getId).toList())) {
            vendidosPorTipo.put(conteo.id(), conteo.total());
        }
        List<EventoEstadisticaView> resultado = new ArrayList<>();
        for (Evento evento : eventos) {
            List<CategoriaEstadisticaView> categorias = new ArrayList<>();
            long vendidos = 0;
            long disponibles = 0;
            BigDecimal ingresos = BigDecimal.ZERO;
            for (TipoEntrada tipo : evento.getTiposEntrada()) {
                long vendidosTipo = vendidosPorTipo.getOrDefault(tipo.getId(), 0L);
                long disponiblesTipo = tipo.getCantidad() == null ? 0 : tipo.getCantidad();
                BigDecimal ingresosTipo = tipo.getPrecio().multiply(BigDecimal.valueOf(vendidosTipo));
                categorias.add(new CategoriaEstadisticaView(tipo.getNombre(), tipo.getPrecio(),
                        vendidosTipo, disponiblesTipo, ingresosTipo));
                vendidos += vendidosTipo;
                disponibles += disponiblesTipo;
                ingresos = ingresos.add(ingresosTipo);
            }
            resultado.add(new EventoEstadisticaView(evento.getId(), evento.getTitulo(),
                    evento.getFechaHora(), evento.isCancelado(), vendidos, disponibles,
                    ingresos, categorias));
        }
        return resultado;
    }

    @Transactional(readOnly = true)
    public List<OpcionView> eventosDelOrganizador(String correo) {
        Usuario organizador = buscarUsuario(correo);
        return eventoRepository.findByOrganizador_IdOrderByFechaHoraAsc(organizador.getId())
                .stream()
                .map(e -> new OpcionView(e.getId(), e.getTitulo()))
                .toList();
    }

    // Boletos vendidos por evento, para la columna de "Mis eventos".
    @Transactional(readOnly = true)
    public Map<Long, Long> vendidosPorEvento(String correo) {
        Usuario organizador = buscarUsuario(correo);
        Map<Long, Long> mapa = new HashMap<>();
        for (ConteoVenta conteo : boletoRepository.contarPorEventoDelOrganizador(organizador.getId())) {
            mapa.put(conteo.id(), conteo.total());
        }
        return mapa;
    }

    // ---------------------------------------------------------------- HU 20

    @Transactional(readOnly = true)
    public PanelGlobalView panelGlobal(Long organizadorId, Long eventoId,
            LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        List<Boleto> boletos = boletoRepository.buscarVentas(
                organizadorId == null ? 0L : organizadorId,
                eventoId == null ? 0L : eventoId,
                inicio(desde), fin(hasta));

        // Una venta = una compra dentro de un evento (una compra puede tener varios eventos).
        Map<String, VentaAcumulada> ventas = new LinkedHashMap<>();
        Set<Long> compras = new HashSet<>();
        BigDecimal ingresos = BigDecimal.ZERO;
        for (Boleto boleto : boletos) {
            TipoEntrada tipo = boleto.getTipoEntrada();
            Evento evento = tipo.getEvento();
            compras.add(boleto.getCompra().getId());
            ingresos = ingresos.add(tipo.getPrecio());
            VentaAcumulada venta = ventas.computeIfAbsent(
                    boleto.getCompra().getId() + ":" + evento.getId(),
                    k -> new VentaAcumulada(boleto, evento));
            venta.boletos++;
            venta.monto = venta.monto.add(tipo.getPrecio());
        }
        List<VentaView> filas = ventas.values().stream().map(VentaAcumulada::aVista).toList();

        return new PanelGlobalView(compras.size(), boletos.size(), ingresos,
                eventoRepository.countByActivoTrue(),
                usuarioRepository.countByRolAndActivoTrueAndAprobadoTrue(RolUsuario.ORGANIZADOR),
                filas);
    }

    @Transactional(readOnly = true)
    public List<OpcionView> organizadoresAprobados() {
        return usuarioRepository
                .findByRolAndActivoTrueAndAprobadoTrueOrderByNombreAsc(RolUsuario.ORGANIZADOR)
                .stream()
                .map(u -> new OpcionView(u.getId(), u.getNombreCompleto() + " · " + u.getCorreo()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OpcionView> todosLosEventos() {
        return eventoRepository.findAllByOrderByTituloAsc().stream()
                .map(e -> new OpcionView(e.getId(), e.getTitulo()))
                .toList();
    }

    // ---------------------------------------------------------------- apoyo

    private Usuario buscarUsuario(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la cuenta."));
    }

    private void validarRango(LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException(
                    "La fecha inicial no puede ser posterior a la fecha final.");
        }
    }

    private LocalDateTime inicio(LocalDate desde) {
        return desde == null ? SIN_LIMITE_INFERIOR : desde.atStartOfDay();
    }

    // El límite superior es exclusivo: se suma un día para incluir la fecha "hasta" completa.
    private LocalDateTime fin(LocalDate hasta) {
        return hasta == null ? SIN_LIMITE_SUPERIOR : hasta.plusDays(1).atStartOfDay();
    }

    private static final class VentaAcumulada {

        private final Boleto primerBoleto;
        private final Evento evento;
        private long boletos;
        private BigDecimal monto = BigDecimal.ZERO;

        private VentaAcumulada(Boleto primerBoleto, Evento evento) {
            this.primerBoleto = primerBoleto;
            this.evento = evento;
        }

        private VentaView aVista() {
            Usuario organizador = evento.getOrganizador();
            return new VentaView(
                    primerBoleto.getCompra().getCodigoOrden(),
                    primerBoleto.getCompra().getFechaCompra(),
                    primerBoleto.getCompra().getComprador().getNombreCompleto(),
                    evento.getTitulo(),
                    organizador == null ? "—" : organizador.getNombreCompleto(),
                    boletos, monto);
        }
    }
}