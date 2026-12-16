package com.eventicket.controller;

import com.eventicket.domain.SolicitudOrganizador;
import com.eventicket.service.SolicitudOrganizadorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/organizador")
public class OrganizadorController {

    private final SolicitudOrganizadorService solicitudService;

    @GetMapping("/solicitud")
    public String solicitud(Model model, Authentication authentication) {
        SolicitudOrganizador solicitud = new SolicitudOrganizador();
        solicitud.setCorreo(authentication.getName());
        model.addAttribute("solicitud", solicitud);
        return "organizador/solicitud";
    }

    @PostMapping("/solicitud")
    public String guardar(@Valid @ModelAttribute("solicitud") SolicitudOrganizador solicitud,
                          BindingResult bindingResult,
                          RedirectAttributes redirectAttributes,
                          Authentication authentication) {
        solicitud.setCorreo(authentication.getName());
        if (!solicitud.isInformacionCorrecta()) {
            bindingResult.rejectValue(
                    "informacionCorrecta",
                    "confirmacion.obligatoria",
                    "Confirme que la información de la organización es correcta."
            );
        }
        if (bindingResult.hasErrors()) {
            return "organizador/solicitud";
        }

        try {
            solicitudService.save(solicitud, authentication.getName());
            redirectAttributes.addFlashAttribute("aviso", "Solicitud enviada. Quedó pendiente de revisión.");
        } catch (IllegalArgumentException e) {
            bindingResult.rejectValue("correo", "correo.duplicado", e.getMessage());
            return "organizador/solicitud";
        }

        return "redirect:/organizador/solicitud";
    }
}
