package com.eventicket.controller;

import com.eventicket.datos.EventoEstadisticaView;
import com.eventicket.service.EstadisticaService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** HU 17: estadísticas de ventas de los eventos del organizador autenticado. */
@Controller
@RequiredArgsConstructor
@RequestMapping("/organizador/eventos/estadisticas")
public class OrganizadorEstadisticaController {

    private final EstadisticaService estadisticaService;

    @GetMapping
    public String estadisticas(
            @RequestParam(required = false) Long eventoId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            Authentication authentication,
            Model model) {
        String correo = authentication.getName();
        List<EventoEstadisticaView> eventos = List.of();
        try {
            eventos = estadisticaService.estadisticasOrganizador(correo, eventoId, desde, hasta);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
        }
        model.addAttribute("eventos", eventos);
        model.addAttribute("totalVendidos", eventos.stream()
                .mapToLong(EventoEstadisticaView::vendidos).sum());
        model.addAttribute("totalDisponibles", eventos.stream()
                .mapToLong(EventoEstadisticaView::disponibles).sum());
        model.addAttribute("totalIngresos", eventos.stream()
                .map(EventoEstadisticaView::ingresos)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("opcionesEventos", estadisticaService.eventosDelOrganizador(correo));
        model.addAttribute("filtroEvento", eventoId);
        model.addAttribute("filtroDesde", desde);
        model.addAttribute("filtroHasta", hasta);
        model.addAttribute("menuActivo", "estadisticas");
        return "organizador/estadisticas";
    }
}