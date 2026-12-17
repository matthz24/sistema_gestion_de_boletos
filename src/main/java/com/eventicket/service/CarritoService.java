/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.eventicket.service;

import com.eventicket.datos.CarritoAgregarForm;
import com.eventicket.datos.CarritoEvento;
import com.eventicket.datos.CarritoLinea;
import com.eventicket.datos.CarritoResumen;
import com.eventicket.datos.CarritoSesion;
import com.eventicket.domain.Evento;
import com.eventicket.domain.TipoEntrada;
import com.eventicket.repository.TipoEntradaRepository;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 *
 * @author josem
 */
@Service
@RequiredArgsConstructor
public class CarritoService {

    private static final String ATRIBUTO_CARRITO = "eventicketCarrito";
    private static final int MAXIMO_POR_CATEGORIA = 10;

    private final TipoEntradaRepository tipoEntradaRepository;

    @Transactional
    public void agregar(HttpSession session, CarritoAgregarForm form) {
        if (form.getEventoId() == null || form.getItems() == null) {
            throw new IllegalArgumentException("No se recibieron los boletos seleccionados.");
        }

        Map<Long, Integer> nuevasCantidades = new LinkedHashMap<>();

        for (CarritoAgregarForm.Item item : form.getItems()) {
            if (item == null || item.getTipoEntradaId() == null
                    || item.getCantidad() == null) {
                continue;
            }

            if (item.getCantidad() < 1) {
                throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
            }

            nuevasCantidades.merge(
                    item.getTipoEntradaId(),
                    item.getCantidad(),
                    Integer::sum
            );
        }

        if (nuevasCantidades.isEmpty()) {
            throw new IllegalArgumentException("Selecciona al menos un boleto.");
        }

        CarritoSesion carrito = obtenerOCrear(session);
        Map<Long, TipoEntrada> tiposValidados = new LinkedHashMap<>();

        // Validamos todo primero para no dejar el carrito actualizado
        for (Map.Entry<Long, Integer> entrada : nuevasCantidades.entrySet()) {
            TipoEntrada tipo = tipoEntradaRepository.findById(entrada.getKey())
                    .orElseThrow(()
                            -> new IllegalArgumentException("No se encontró una categoría de boleto."));

            if (!Objects.equals(tipo.getEvento().getId(), form.getEventoId())
                    || !tipo.getEvento().isActivo()) {
                throw new IllegalArgumentException(
                        "El boleto no corresponde a un evento disponible."
                );
            }

            int disponibles = tipo.getCantidad() == null ? 0 : tipo.getCantidad();
            int yaEnCarrito = carrito.getCantidades()
                    .getOrDefault(tipo.getId(), 0);
            int totalSeleccionado = yaEnCarrito + entrada.getValue();
            int limite = Math.min(MAXIMO_POR_CATEGORIA, disponibles);

            if (totalSeleccionado > limite) {
                throw new IllegalArgumentException(
                        "La cantidad supera las unidades disponibles para "
                        + tipo.getNombre() + "."
                );
            }

            tiposValidados.put(tipo.getId(), tipo);
        }

        nuevasCantidades.forEach((id, cantidad)
                -> carrito.getCantidades().merge(id, cantidad, Integer::sum)
        );
    }

    @Transactional(readOnly = true)
    public CarritoResumen obtenerResumen(HttpSession session) {
        CarritoSesion carrito = obtenerOCrear(session);
        List<CarritoLinea> lineas = new ArrayList<>();
        Map<Long, Evento> eventosPorId = new LinkedHashMap<>();
        BigDecimal total = BigDecimal.ZERO;

        Iterator<Map.Entry<Long, Integer>> iterator
                = carrito.getCantidades().entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<Long, Integer> entrada = iterator.next();

            TipoEntrada tipo = tipoEntradaRepository.findById(entrada.getKey())
                    .orElse(null);

            // Elimina del carrito entradas que ya no existen o eventos inactivos.
            if (tipo == null || !tipo.getEvento().isActivo()) {
                iterator.remove();
                continue;
            }

            int cantidad = entrada.getValue();
            int disponibles = tipo.getCantidad() == null ? 0 : tipo.getCantidad();
            eventosPorId.putIfAbsent(tipo.getEvento().getId(), tipo.getEvento());
            BigDecimal subtotal = tipo.getPrecio()
                    .multiply(BigDecimal.valueOf(cantidad));

            lineas.add(new CarritoLinea(
                    tipo.getId(),
                    tipo.getEvento().getId(),
                    tipo.getEvento().getTitulo(),
                    tipo.getNombre(),
                    tipo.getPrecio(),
                    cantidad,
                    disponibles,
                    subtotal
            ));

            total = total.add(subtotal);
        }

        Map<Long, List<CarritoLinea>> lineasPorEvento = new LinkedHashMap<>();
        for (CarritoLinea linea : lineas) {
            lineasPorEvento.computeIfAbsent(linea.getEventoId(), id -> new ArrayList<>())
                    .add(linea);
        }

        List<CarritoEvento> eventos = new ArrayList<>();
        lineasPorEvento.forEach((eventoId, lineasEvento) -> {
            Evento evento = eventosPorId.get(eventoId);
            eventos.add(new CarritoEvento(
                    evento.getId(),
                    evento.getTitulo(),
                    evento.getFechaBanner(),
                    evento.getFechaLarga(),
                    evento.getVenue().getNombreCompleto(),
                    evento.getEstiloFondo(),
                    lineasEvento
            ));
        });

        BigDecimal cargoServicio = total
                .multiply(new BigDecimal("0.05"))
                .setScale(0, RoundingMode.HALF_UP);
        return new CarritoResumen(
                eventos,
                total,
                cargoServicio,
                total.add(cargoServicio)
        );
    }

    @Transactional
    public void actualizar(HttpSession session, Long tipoEntradaId, Integer cantidad) {
        CarritoSesion carrito = obtenerOCrear(session);

        if (tipoEntradaId == null || cantidad == null) {
            throw new IllegalArgumentException("Faltan datos para actualizar el boleto.");
        }

        if (cantidad <= 0) {
            carrito.getCantidades().remove(tipoEntradaId);
            return;
        }

        TipoEntrada tipo = tipoEntradaRepository.findById(tipoEntradaId)
                .orElseThrow(()
                        -> new IllegalArgumentException("No se encontró esa categoría."));

        int disponibles = tipo.getCantidad() == null ? 0 : tipo.getCantidad();
        int limite = Math.min(MAXIMO_POR_CATEGORIA, disponibles);

        if (!tipo.getEvento().isActivo() || cantidad > limite) {
            throw new IllegalArgumentException(
                    "La cantidad supera las unidades disponibles."
            );
        }

        carrito.getCantidades().put(tipoEntradaId, cantidad);
    }

    public void eliminar(HttpSession session, Long tipoEntradaId) {
        obtenerOCrear(session).getCantidades().remove(tipoEntradaId);
    }

    public Map<Long, Integer> obtenerCantidades(HttpSession session) {
        return new LinkedHashMap<>(obtenerOCrear(session).getCantidades());
    }

    public void limpiar(HttpSession session) {
        session.removeAttribute(ATRIBUTO_CARRITO);
    }

    private CarritoSesion obtenerOCrear(HttpSession session) {
        Object valor = session.getAttribute(ATRIBUTO_CARRITO);

        if (valor instanceof CarritoSesion carrito) {
            return carrito;
        }

        CarritoSesion carrito = new CarritoSesion();
        session.setAttribute(ATRIBUTO_CARRITO, carrito);
        return carrito;
    }
}
