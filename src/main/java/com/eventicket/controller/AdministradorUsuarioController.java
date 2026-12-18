package com.eventicket.controller;

import com.eventicket.domain.Usuario;
import com.eventicket.service.UsuarioService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** HU 22: activar, desactivar y eliminar usuarios (solo administrador). */
@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/usuarios")
public class AdministradorUsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping
    public String listar(Authentication authentication, Model model) {
        List<Usuario> usuarios = usuarioService.listar();
        model.addAttribute("usuarios", usuarios);
        model.addAttribute("activosCount", usuarios.stream().filter(Usuario::isActivo).count());
        model.addAttribute("inactivosCount", usuarios.stream().filter(u -> !u.isActivo()).count());
        model.addAttribute("correoActual", authentication.getName());
        model.addAttribute("menuActivo", "usuarios");
        return "admin/usuarios";
    }

    @PostMapping("/{id}/activar")
    public String activar(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            usuarioService.activar(id);
            redirectAttributes.addFlashAttribute("aviso", "El usuario fue activado.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/{id}/desactivar")
    public String desactivar(@PathVariable Long id, Authentication authentication,
            RedirectAttributes redirectAttributes) {
        try {
            usuarioService.desactivar(id, authentication.getName());
            redirectAttributes.addFlashAttribute("aviso",
                    "El usuario fue desactivado y ya no puede acceder a la plataforma.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id, Authentication authentication,
            RedirectAttributes redirectAttributes) {
        try {
            usuarioService.eliminar(id, authentication.getName());
            redirectAttributes.addFlashAttribute("aviso", "El usuario fue eliminado.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }
}