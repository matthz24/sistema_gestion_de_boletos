/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.eventicket.controller;
import com.eventicket.datos.CarritoAgregarForm;
import com.eventicket.datos.PagoTarjetaForm;
import com.eventicket.service.CarritoService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
/**
 *
 * @author josem
 */
@Controller
@RequiredArgsConstructor
@RequestMapping("/carrito")
public class CarritoController {
    
    private final CarritoService carritoService;

    @GetMapping
    public String mostrar(HttpSession session, Model model) {
        model.addAttribute("resumen", carritoService.obtenerResumen(session));
        model.addAttribute("pagoTarjetaForm", new PagoTarjetaForm());
        return "carrito/index";
    }

    @PostMapping("/agregar")
    public String agregar(
            @ModelAttribute CarritoAgregarForm form,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        try {
            carritoService.agregar(session, form);
            redirectAttributes.addFlashAttribute(
                    "aviso", "Los boletos se agregaron al carrito."
            );
            return "redirect:/carrito";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());

            if (form.getEventoId() != null) {
                return "redirect:/eventos/" + form.getEventoId();
            }
            return "redirect:/eventos";
        }
    }

    @PostMapping("/actualizar")
    public String actualizar(
            @RequestParam Long tipoEntradaId,
            @RequestParam Integer cantidad,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        try {
            carritoService.actualizar(session, tipoEntradaId, cantidad);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/carrito";
    }

    @PostMapping("/eliminar")
    public String eliminar(
            @RequestParam Long tipoEntradaId,
            HttpSession session) {
        carritoService.eliminar(session, tipoEntradaId);
        return "redirect:/carrito";
    }
}
