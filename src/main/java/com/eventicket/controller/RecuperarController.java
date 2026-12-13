/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.eventicket.controller;

import com.eventicket.service.RecuperarService;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 *Solicitud para cambiar de contraseña por correo mediante enlace 
 * @author josem
 */
@Controller
@RequestMapping("/auth")
@RequiredArgsConstructor
public class RecuperarController {
    
    // Mismo mensaje exista o no la cuenta: evita descubrir correos registrados
    private static final String AVISO_GENERICO =
            "Si existe una cuenta asociada a ese correo, recibirás instrucciones en unos minutos.";

    private final RecuperarService recuperarService;

    @GetMapping("/recuperar")
    public String recuperar() {
        return "auth/recuperar";
    }

    @PostMapping("/recuperar")
    public String solicitar(@RequestParam("correo") String correo,
            RedirectAttributes redirectAttributes) {
        recuperarService.solicitarRecuperacion(correo);
        redirectAttributes.addFlashAttribute("aviso", AVISO_GENERICO);
        return "redirect:/auth/recuperar";   // POST → redirect → GET (no reenvía al recargar)
    }

    @GetMapping("/restablecer/{token}")
    public String formulario(@PathVariable("token") String token,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (recuperarService.validarToken(token).isEmpty()) {
            redirectAttributes.addFlashAttribute("error",
                    "El enlace es inválido o expiró. Solicita uno nuevo.");
            return "redirect:/auth/recuperar";
        }
        model.addAttribute("token", token);
        return "auth/restablecer";
    }

    @PostMapping("/restablecer")
    public String restablecer(@RequestParam("token") String token,
            @RequestParam("nuevaContrasena") String nueva,
            @RequestParam("confirmarContrasena") String confirmar,
            Model model,
            RedirectAttributes redirectAttributes) {

        String error = validarContrasena(nueva, confirmar);
        if (error != null) {
            model.addAttribute("token", token);
            model.addAttribute("error", error);
            return "auth/restablecer";
        }

        if (!recuperarService.restablecer(token, nueva)) {
            redirectAttributes.addFlashAttribute("error",
                    "El enlace es inválido o expiró. Solicita uno nuevo.");
            return "redirect:/auth/recuperar";
        }

        return "redirect:/login?recuperada";
    }

    // Mismas reglas que el registro: 8 a 72 caracteres y 72 bytes máx. para BCrypt
    private String validarContrasena(String nueva, String confirmar) {
        if (nueva == null || nueva.isBlank()) {
            return "Escriba la contraseña.";
        }
        if (nueva.length() < 8 || nueva.length() > 72) {
            return "La contraseña debe de tener entre 8 y 72 caracteres.";
        }
        if (nueva.getBytes(StandardCharsets.UTF_8).length > 72) {
            return "La contraseña es demasiado larga.";
        }
        if (!nueva.equals(confirmar)) {
            return "Las contraseñas no coinciden.";
        }
        return null;
    }
}