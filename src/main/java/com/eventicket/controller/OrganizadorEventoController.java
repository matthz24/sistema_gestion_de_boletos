/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.eventicket.controller;

import com.eventicket.datos.EventoForm;
import com.eventicket.datos.EventoEdicionForm;
import com.eventicket.domain.EstadoRevisionEvento;
import com.eventicket.domain.Evento;
import com.eventicket.repository.CategoriaRepository;
import com.eventicket.repository.VenueRepository;
import com.eventicket.service.EstadisticaService;
import com.eventicket.service.EventoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

/**
 *
 * @author josem
 */
@Controller
@RequiredArgsConstructor
@RequestMapping("/organizador/eventos")
public class OrganizadorEventoController {

    private final EventoService eventoService;
    private final EstadisticaService estadisticaService;
    private final VenueRepository venueRepository;
    private final CategoriaRepository categoriaRepository;

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        prepararFormulario(model);
        model.addAttribute("eventoForm", new EventoForm());
        return "evento/crear";
    }

    @PostMapping("/nuevo")
    public String guardar(@Valid @ModelAttribute("eventoForm") EventoForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes,
            Authentication authentication,
            @RequestParam(value = "portada", required = false) MultipartFile portada,
            @RequestParam(value = "banner", required = false) MultipartFile banner) {
        if (bindingResult.hasErrors()) {
            prepararFormulario(model);
            return "evento/crear";
        }

        try {
            String aviso = eventoService.crearBorrador(
                    form, authentication.getName(), portada, banner);
            redirectAttributes.addFlashAttribute("aviso", aviso);
            return "redirect:/organizador/eventos/nuevo?exito";
        } catch (IllegalArgumentException | IllegalStateException e) {
            bindingResult.reject("evento", e.getMessage());
            prepararFormulario(model);
            return "evento/crear";
        }
    }

    @GetMapping("/mis-eventos")
    public String misEventos(Authentication authentication, Model model) {
        model.addAttribute(
                "eventos",
                eventoService.listarTodosDelOrganizador(authentication.getName())
        );
        model.addAttribute("vendidos",
                estadisticaService.vendidosPorEvento(authentication.getName()));
        model.addAttribute("menuActivo", "mis-eventos");
        return "organizador/mis-eventos";
    }

    @GetMapping("/estado")
    public String estadoEventos(Authentication authentication, Model model) {
        List<Evento> eventos =
                eventoService.listarDelOrganizador(authentication.getName());

        model.addAttribute("eventos", eventos);
        model.addAttribute("pendientesCount", contarEstado(
                eventos, EstadoRevisionEvento.PENDIENTE));
        model.addAttribute("aprobadosCount", eventos.stream()
                .filter(evento -> evento.isActivo()
                        || evento.getEstadoRevision() == EstadoRevisionEvento.APROBADO)
                .count());
        model.addAttribute("cambiosCount", contarEstado(
                eventos, EstadoRevisionEvento.CAMBIO_PENDIENTE));
        model.addAttribute("rechazadosCount", contarEstado(
                eventos, EstadoRevisionEvento.RECHAZADO));
        model.addAttribute("menuActivo", "estado-eventos");

        return "organizador/estado-eventos";
    }

    private long contarEstado(List<Evento> eventos, EstadoRevisionEvento estado) {
        return eventos.stream()
                .filter(evento -> evento.getEstadoRevision() == estado)
                .count();
    }

    @GetMapping("/{id}/editar")
    public String mostrarEdicion(
            @PathVariable Long id,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            prepararEdicion(model);
            model.addAttribute("eventoForm",
                    eventoService.cargarEdicion(id, authentication.getName()));
            model.addAttribute("imagenes",
                    eventoService.cargarImagenesEdicion(id, authentication.getName()));
            model.addAttribute("eventoId", id);
            return "evento/editar";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/organizador/eventos/mis-eventos";
        }
    }

    @PostMapping("/{id}/editar")
    public String guardarEdicion(
            @PathVariable Long id,
            @Valid @ModelAttribute("eventoForm") EventoEdicionForm form,
            BindingResult bindingResult,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes,
            @RequestParam(value = "portada", required = false) MultipartFile portada,
            @RequestParam(value = "banner", required = false) MultipartFile banner) {
        if (bindingResult.hasErrors()) {
            prepararEdicion(model);
            model.addAttribute("imagenes",
                    eventoService.cargarImagenesEdicion(id, authentication.getName()));
            model.addAttribute("eventoId", id);
            return "evento/editar";
        }

        try {
            String avisoImagen = eventoService.editar(
                    id, form, authentication.getName(), portada, banner);
            redirectAttributes.addFlashAttribute(
                    "aviso", avisoImagen == null
                            ? "Los cambios se guardaron."
                            : "Los cambios se guardaron. " + avisoImagen);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/organizador/eventos/mis-eventos";
    }

    @PostMapping("/{id}/publicar")
    public String publicar(
            @PathVariable Long id,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {
        try {
            eventoService.publicar(id, authentication.getName());
            redirectAttributes.addFlashAttribute(
                    "aviso", "El evento se publicó correctamente."
            );
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/organizador/eventos/mis-eventos";
    }

    @PostMapping("/{id}/cancelar")
    public String cancelar(
            @PathVariable Long id,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {
        try {
            int notificados = eventoService.cancelar(id, authentication.getName());
            redirectAttributes.addFlashAttribute("aviso",
                    "El evento fue cancelado y ya no está disponible para la compra."
                    + (notificados == 0 ? ""
                            : " Se notificará a " + notificados
                            + (notificados == 1 ? " comprador." : " compradores.")));
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/organizador/eventos/mis-eventos";
    }

    private void prepararFormulario(Model model) {
        model.addAttribute("venues", venueRepository.findAllByOrderByNombreAsc());
        model.addAttribute("categorias", categoriaRepository.findAllByOrderByNombreAsc());
        model.addAttribute("menuActivo", "crear-evento");
    }

    private void prepararEdicion(Model model) {
        model.addAttribute("venues", venueRepository.findAllByOrderByNombreAsc());
        model.addAttribute("categorias", categoriaRepository.findAllByOrderByNombreAsc());
        model.addAttribute("menuActivo", "mis-eventos");
    }
}