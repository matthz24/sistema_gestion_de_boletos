/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.eventicket.service;

import com.eventicket.datos.EventoForm;
import com.eventicket.domain.Categoria;
import com.eventicket.domain.Evento;
import com.eventicket.domain.RolUsuario;
import com.eventicket.domain.TipoEntrada;
import com.eventicket.domain.Usuario;
import com.eventicket.domain.Venue;
import com.eventicket.repository.CategoriaRepository;
import com.eventicket.repository.EventoRepository;
import com.eventicket.repository.UsuarioRepository;
import com.eventicket.repository.VenueRepository;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 *
 * @author josem
 */
@Service
@RequiredArgsConstructor
public class EventoService {

    private final EventoRepository eventoRepository;
    private final CategoriaRepository categoriaRepository;
    private final VenueRepository venueRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional
    public void crearBorrador(EventoForm form, String correoOrganizador) {
        Usuario organizador = usuarioRepository.findByCorreoIgnoreCase(correoOrganizador)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la cuenta del organizador."
                ));

        if (organizador.getRol() != RolUsuario.ORGANIZADOR
                || !organizador.isActivo()
                || !organizador.isAprobado()) {
            throw new IllegalStateException(
                    "La cuenta no está aprobada para crear eventos."
            );
        }

        LocalDateTime fechaHora = form.getFecha().atTime(form.getHora());
        if (!fechaHora.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "La fecha y hora del evento deben ser futuras."
            );
        }

        Set<String> nombresCategorias = new HashSet<>();
        for (var tipo : form.getTiposEntrada()) {
            String nombre = tipo.getNombre().trim().toLowerCase(Locale.ROOT);
            if (!nombresCategorias.add(nombre)) {
                throw new IllegalArgumentException(
                        "No puedes repetir el nombre de una categoría de boletos."
                );
            }
        }

        Categoria categoria = categoriaRepository.findById(form.getCategoriaId())
                .orElseThrow(()
                        -> new IllegalArgumentException("La categoría seleccionada no existe."));

        Venue venue = venueRepository.findById(form.getVenueId())
                .orElseThrow(()
                        -> new IllegalArgumentException("El venue seleccionado no existe."));

        Evento evento = new Evento();
        evento.setTitulo(form.getTitulo().trim());
        evento.setDescripcion(form.getDescripcion().trim());
        evento.setFechaHora(fechaHora);
        evento.setCategoria(categoria);
        evento.setVenue(venue);
        evento.setOrganizador(organizador);
        evento.setActivo(false);

        long totalBoletos = form.getTiposEntrada().stream()
                .mapToLong(tipo -> tipo.getCantidad())
                .sum();

        if (totalBoletos > venue.getCapacidad()) {
            throw new IllegalArgumentException(
                    "La cantidad total de boletos no puede superar el aforo del venue."
            );
        }

        for (var tipoForm : form.getTiposEntrada()) {
            TipoEntrada tipoEntrada = new TipoEntrada();
            tipoEntrada.setNombre(tipoForm.getNombre().trim());
            tipoEntrada.setPrecio(tipoForm.getPrecio());
            tipoEntrada.setCantidad(tipoForm.getCantidad());

            evento.agregarTipoEntrada(tipoEntrada);
        }

        eventoRepository.save(evento);
    }

    @Transactional(readOnly = true)
    public List<Evento> listarDelOrganizador(String correoOrganizador) {
        Usuario organizador = usuarioRepository.findByCorreoIgnoreCase(correoOrganizador)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la cuenta del organizador."
                ));

        return eventoRepository.findByOrganizador_IdOrderByFechaHoraAsc(organizador.getId());
    }

    @Transactional
    public void publicar(Long eventoId, String correoOrganizador) {
        Usuario organizador = usuarioRepository.findByCorreoIgnoreCase(correoOrganizador)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la cuenta del organizador."
                ));

        Evento evento = eventoRepository
                .findByIdAndOrganizador_Id(eventoId, organizador.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró un evento propio con ese identificador."
                ));

        if (!evento.getFechaHora().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "Solo puedes publicar eventos con fecha y hora futuras."
            );
        }

        if (evento.getTiposEntrada().isEmpty()) {
            throw new IllegalStateException(
                    "Agrega al menos una categoría de boletos antes de publicar."
            );
        }

        evento.setActivo(true);
    }
}
