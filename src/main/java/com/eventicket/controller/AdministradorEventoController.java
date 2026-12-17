package com.eventicket.controller;

import com.eventicket.domain.EstadoRevisionEvento;
import com.eventicket.domain.Evento;
import com.eventicket.service.EventoService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/eventos")
public class AdministradorEventoController {

    private final EventoService eventoService;

    @GetMapping({"", "/solicitudes"})
    public String solicitudes(Model model) {
        List<Evento> eventos = eventoService.listarParaRevisionAdministrativa();
        model.addAttribute("eventos", eventos);
        model.addAttribute("pendientesCount", contar(eventos, EstadoRevisionEvento.PENDIENTE));
        model.addAttribute("aprobadosCount", contar(eventos, EstadoRevisionEvento.APROBADO));
        model.addAttribute("cambiosCount", contar(eventos, EstadoRevisionEvento.CAMBIO_PENDIENTE));
        model.addAttribute("rechazadosCount", contar(eventos, EstadoRevisionEvento.RECHAZADO));
        model.addAttribute("menuActivo", "eventos");
        return "admin/eventos";
    }

    @PostMapping("/{id}/aprobar")
    public String aprobar(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            eventoService.aprobarRevision(id);
            redirectAttributes.addFlashAttribute(
                    "aviso", "El evento fue aprobado y el organizador ya puede publicarlo.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/eventos/solicitudes";
    }

    @PostMapping("/{id}/rechazar")
    public String rechazar(
            @PathVariable Long id,
            @RequestParam(name = "motivo", required = false) String motivo,
            RedirectAttributes redirectAttributes) {
        try {
            eventoService.rechazarRevision(id, motivo);
            redirectAttributes.addFlashAttribute("aviso", "El evento fue rechazado.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/eventos/solicitudes";
    }

    private long contar(List<Evento> eventos, EstadoRevisionEvento estado) {
        return eventos.stream()
                .filter(evento -> evento.getEstadoRevision() == estado)
                .count();
    }
}
