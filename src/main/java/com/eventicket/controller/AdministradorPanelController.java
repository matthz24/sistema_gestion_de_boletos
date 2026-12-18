package com.eventicket.controller;

import com.eventicket.datos.PanelGlobalView;
import com.eventicket.service.EstadisticaService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/panel")
public class AdministradorPanelController {

    private final EstadisticaService estadisticaService;

    @GetMapping
    public String panel(
            @RequestParam(required = false) Long organizadorId,
            @RequestParam(required = false) Long eventoId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            Model model) {
        PanelGlobalView panel;
        try {
            panel = estadisticaService.panelGlobal(organizadorId, eventoId, desde, hasta);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            panel = estadisticaService.panelGlobal(null, null, null, null);
            organizadorId = null;
            eventoId = null;
            desde = null;
            hasta = null;
        }
        model.addAttribute("panel", panel);
        model.addAttribute("organizadores", estadisticaService.organizadoresAprobados());
        model.addAttribute("eventosOpciones", estadisticaService.todosLosEventos());
        model.addAttribute("filtroOrganizador", organizadorId);
        model.addAttribute("filtroEvento", eventoId);
        model.addAttribute("filtroDesde", desde);
        model.addAttribute("filtroHasta", hasta);
        model.addAttribute("hayFiltros", organizadorId != null || eventoId != null
                || desde != null || hasta != null);
        model.addAttribute("menuActivo", "panel");
        return "admin/panel";
    }
}