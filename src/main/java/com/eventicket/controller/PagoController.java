package com.eventicket.controller;

import com.eventicket.datos.CompraConfirmacionView;
import com.eventicket.datos.PagoTarjetaForm;
import com.eventicket.service.CarritoService;
import com.eventicket.service.PagoService;
import com.eventicket.service.QrCodeService;
import com.google.zxing.WriterException;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class PagoController {

    private final PagoService pagoService;
    private final CarritoService carritoService;
    private final QrCodeService qrCodeService;

    @PostMapping("/pago/procesar")
    public String procesar(
            @Valid @ModelAttribute("pagoTarjetaForm") PagoTarjetaForm form,
            BindingResult bindingResult,
            Authentication authentication,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            form.setNumero("");
            form.setCvv("");
            if (bindingResult.getFieldError("aceptaCondiciones") != null) {
                model.addAttribute("errorCondiciones",
                        bindingResult.getFieldError("aceptaCondiciones").getDefaultMessage());
            }
            model.addAttribute("resumen", carritoService.obtenerResumen(session));
            return "carrito/index";
        }

        try {
            String codigoOrden = pagoService.procesarCompra(
                    session, authentication.getName(), form);
            return "redirect:/compras/detalle/" + codigoOrden;
        } catch (IllegalArgumentException e) {
            form.setNumero("");
            form.setCvv("");
            model.addAttribute("errorPago", e.getMessage());
            model.addAttribute("resumen", carritoService.obtenerResumen(session));
            return "carrito/index";
        }
    }

    // Ruta anterior (enlaces de correos viejos): se redirige al detalle de compra.
    @GetMapping("/compras/confirmacion/{codigoOrden}")
    public String confirmacion(@PathVariable String codigoOrden) {
        return "redirect:/compras/detalle/" + codigoOrden;
    }

    @GetMapping("/compras/detalle/{codigoOrden}")
    public String detalle(
            @PathVariable String codigoOrden,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            model.addAttribute("compra",
                    pagoService.buscarDetalle(codigoOrden, authentication.getName()));
            return "compra/detalle";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/compras/historial";
        }
    }

    @GetMapping("/compras/historial")
    public String historial(Authentication authentication, Model model) {
        model.addAttribute("compras",
                pagoService.listarCompras(authentication.getName()));
        return "compra/historial";
    }

    @GetMapping(value = "/compras/boletos/{codigoQr}/qr", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> qrBoleto(
            @PathVariable String codigoQr,
            Authentication authentication) {
        if (!pagoService.perteneceAlComprador(codigoQr, authentication.getName())) {
            return ResponseEntity.notFound().build();
        }

        try {
            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_PNG)
                    .cacheControl(CacheControl.noStore())
                    .body(qrCodeService.generarPng(codigoQr));
        } catch (WriterException | IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}