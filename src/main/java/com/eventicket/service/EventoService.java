/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.eventicket.service;

import com.eventicket.datos.EventoForm;
import com.eventicket.datos.EventoEdicionForm;
import com.eventicket.datos.EventoImagenesView;
import com.eventicket.domain.Categoria;
import com.eventicket.domain.Evento;
import com.eventicket.domain.EstadoRevisionEvento;
import com.eventicket.domain.RolUsuario;
import com.eventicket.domain.TipoEntrada;
import com.eventicket.domain.Usuario;
import com.eventicket.domain.Venue;
import com.eventicket.eventos.EventoCambioEvent;
import com.eventicket.repository.BoletoRepository;
import com.eventicket.repository.CategoriaRepository;
import com.eventicket.repository.EventoRepository;
import com.eventicket.repository.UsuarioRepository;
import com.eventicket.repository.VenueRepository;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 *
 * @author josem
 */
@Slf4j  
@Service
@RequiredArgsConstructor
public class EventoService {

    private final EventoRepository eventoRepository;
    private final CategoriaRepository categoriaRepository;
    private final VenueRepository venueRepository;
    private final UsuarioRepository usuarioRepository;
    private final FirebaseStorageService firebaseStorageService;
    private final BoletoRepository boletoRepository;
    private final ApplicationEventPublisher eventPublisher; 

        
    // Límite de cada imagen:10 MB
    private static final long MAX_IMAGEN_BYTES = 10L * 1024 * 1024;

    @Transactional
    public String crearBorrador(EventoForm form, String correoOrganizador,
            MultipartFile portada, MultipartFile banner) {

        // Las imágenes se validan ANTES de guardar nada:
        // si hay error, BindingResult lo muestra y no se crea el evento
        validarImagen(portada, "portada");
        validarImagen(banner, "banner");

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
        if (venue.getCapacidad() > 1000) {
            evento.setEstadoRevision(EstadoRevisionEvento.PENDIENTE);
            evento.setMotivoRevision(
                    "Pendiente de aprobación por la capacidad del recinto.");
        } else {
            evento.setEstadoRevision(EstadoRevisionEvento.NO_REQUIERE_APROBACION);
        }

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

        // PASO1: se guarda el borrador para obtener el ID
        eventoRepository.save(evento);

        // PASO2: se suben las imágenes a Firebase y se guardan las URLs
        StringBuilder avisos = new StringBuilder();

        String urlPortada = subirImagen(portada, "portada", evento.getId(), avisos);
        if (urlPortada != null) {
            evento.setImagenUrl(urlPortada);
        }

        String urlBanner = subirImagen(banner, "banner", evento.getId(), avisos);
        if (urlBanner != null) {
            evento.setBannerUrl(urlBanner);
        }

        // PASO3: se guardan las URLs en el evento
        eventoRepository.save(evento);

        String mensaje = evento.getEstadoRevision() == EstadoRevisionEvento.PENDIENTE
                ? "El evento se guardó y se envió a aprobación del administrador."
                : "El evento se guardó como borrador.";
        return avisos.isEmpty() ? mensaje : mensaje + " " + avisos.toString().trim();
    }

    // PNG o JPG y máximo10 MB; lanza el error que BindingResult muestra en el form
    private void validarImagen(MultipartFile archivo, String nombreCampo) {
        if (archivo == null || archivo.isEmpty()) {
            return;   // las imágenes son opcionales
        }

        String tipo = archivo.getContentType();
        String nombre = archivo.getOriginalFilename() == null
                ? "" : archivo.getOriginalFilename().toLowerCase(Locale.ROOT);

        boolean tipoValido = "image/png".equals(tipo) || "image/jpeg".equals(tipo);
        boolean extensionValida = nombre.endsWith(".png")
                || nombre.endsWith(".jpg") || nombre.endsWith(".jpeg");

        if (!tipoValido || !extensionValida) {
            throw new IllegalArgumentException(
                    "La " + nombreCampo + " debe ser una imagen PNG o JPG.");
        }

        if (archivo.getSize() > MAX_IMAGEN_BYTES) {
            throw new IllegalArgumentException(
                    "La " + nombreCampo + " no puede superar los10 MB.");
        }
    }

    // Si Firebase falla, el evento SÍ se guarda (sin imagen) y se avisa
    private String subirImagen(MultipartFile archivo, String prefijo,
            Long eventoId, StringBuilder avisos) {
        if (archivo == null || archivo.isEmpty()) {
            return null;
        }
        try {
            return firebaseStorageService.uploadImage(archivo, "evento", prefijo, eventoId);
        } catch (IOException e) {
            log.error("No se pudo subir la {} del evento {}", prefijo, eventoId, e);
            avisos.append("La ").append(prefijo)
                    .append(" no pudo subirse a Firebase. ");
            return null;
        }
    }

    @Transactional(readOnly = true)
    public EventoEdicionForm cargarEdicion(Long id, String correoOrganizador) {
        Usuario organizador = usuarioRepository.findByCorreoIgnoreCase(correoOrganizador)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la cuenta del organizador."));

        Evento evento = eventoRepository.findByIdAndOrganizador_Id(id, organizador.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró un evento propio con ese identificador."));

        if (evento.isCancelado()) {
            throw new IllegalArgumentException("El evento ya fue cancelado.");
        }
        exigirEventoNoOcurrido(evento);
        EventoEdicionForm form = new EventoEdicionForm();
        form.setTitulo(evento.getTitulo());
        form.setDescripcion(evento.getDescripcion());
        form.setFecha(evento.getFechaHora().toLocalDate());
        form.setHora(evento.getFechaHora().toLocalTime());
        form.setVenueId(evento.getVenue().getId());
        form.setCategoriaId(evento.getCategoria().getId());
        return form;
    }

    @Transactional(readOnly = true)
    public EventoImagenesView cargarImagenesEdicion(Long id, String correoOrganizador) {
        Usuario organizador = usuarioRepository.findByCorreoIgnoreCase(correoOrganizador)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la cuenta del organizador."));

        Evento evento = eventoRepository.findByIdAndOrganizador_Id(id, organizador.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró un evento propio con ese identificador."));

        if (evento.isCancelado()) {
            throw new IllegalArgumentException("El evento ya fue cancelado.");
        }
        exigirEventoNoOcurrido(evento);
        return new EventoImagenesView(evento.getImagenUrl(), evento.getBannerUrl());
    }

    @Transactional
    public String editar(Long id, EventoEdicionForm form, String correoOrganizador,
            MultipartFile portada, MultipartFile banner) {
        validarImagen(portada, "portada");
        validarImagen(banner, "banner");

        Usuario organizador = usuarioRepository.findByCorreoIgnoreCase(correoOrganizador)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la cuenta del organizador."));

        Evento evento = eventoRepository.findByIdAndOrganizador_Id(id, organizador.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró un evento propio con ese identificador."));

        if (evento.isCancelado()) {
            throw new IllegalArgumentException("No puedes editar un evento cancelado.");
        }
        exigirEventoNoOcurrido(evento);

        LocalDateTime fechaHora = form.getFecha().atTime(form.getHora());
        if (!fechaHora.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "La fecha y hora del evento deben ser futuras.");
        }

        Venue venue = venueRepository.findById(form.getVenueId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "El venue seleccionado no existe."));
        Categoria categoria = categoriaRepository.findById(form.getCategoriaId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "La categoría seleccionada no existe."));

        long cantidadBoletos = evento.getTiposEntrada().stream()
                .mapToLong(tipo -> tipo.getCantidad() == null ? 0 : tipo.getCantidad())
                .sum();
        if (cantidadBoletos > venue.getCapacidad()) {
            throw new IllegalArgumentException(
                    "La cantidad de boletos configurada supera el aforo del venue.");
        }

        EstadoRevisionEvento estadoAnterior = evento.getEstadoRevision();
        boolean estabaActivo = evento.isActivo();
        // Se registra qué cambió para avisar a quienes ya compraron boletos.
        List<String> cambios = detectarCambios(evento, form, fechaHora, venue);

        evento.setTitulo(form.getTitulo().trim());
        evento.setDescripcion(form.getDescripcion().trim());
        evento.setFechaHora(fechaHora);
        evento.setVenue(venue);
        evento.setCategoria(categoria);

        StringBuilder avisos = new StringBuilder();
        if (venue.getCapacidad() > 1000) {
            boolean cambioDeEventoAprobado = estabaActivo
                    || estadoAnterior == EstadoRevisionEvento.APROBADO
                    || estadoAnterior == EstadoRevisionEvento.CAMBIO_PENDIENTE;
            evento.setEstadoRevision(cambioDeEventoAprobado
                    ? EstadoRevisionEvento.CAMBIO_PENDIENTE
                    : EstadoRevisionEvento.PENDIENTE);
            evento.setMotivoRevision(cambioDeEventoAprobado
                    ? "El organizador actualizó el evento; valide los cambios."
                    : "Evento enviado a aprobación por la capacidad del recinto.");
            evento.setActivo(false);
            avisos.append(cambioDeEventoAprobado
                    ? "Los cambios requieren validación del administrador. "
                    : "El evento fue enviado a aprobación del administrador. ");
        } else {
            evento.setEstadoRevision(EstadoRevisionEvento.NO_REQUIERE_APROBACION);
            evento.setMotivoRevision(null);
        }

        // Si no se selecciona un archivo nuevo, se conserva la URL existente.
        String nuevaPortada = subirImagen(portada, "portada", evento.getId(), avisos);
        if (nuevaPortada != null) {
            evento.setImagenUrl(nuevaPortada);
        }

        String nuevoBanner = subirImagen(banner, "banner", evento.getId(), avisos);
        if (nuevoBanner != null) {
            evento.setBannerUrl(nuevoBanner);
        }

        // Si hay boletos vendidos, se notifica a los compradores tras guardar los cambios.
        if (!cambios.isEmpty()) {
            List<String> compradores = boletoRepository.correosCompradoresDelEvento(evento.getId());
            if (!compradores.isEmpty()) {
                eventPublisher.publishEvent(new EventoCambioEvent(
                        EventoCambioEvent.Tipo.MODIFICADO, evento.getTitulo(),
                        evento.getFechaHora(), venue.getNombreCompleto(),
                        cambios, compradores));
                avisos.append("Se notificará a ").append(compradores.size())
                        .append(compradores.size() == 1 ? " comprador. " : " compradores. ");
            }
        }
        // Categorías y estado publicado/borrador se conservan.
        return avisos.isEmpty() ? null : avisos.toString().trim();
    }

    private List<String> detectarCambios(Evento evento, EventoEdicionForm form,
            LocalDateTime nuevaFecha, Venue nuevoVenue) {
        List<String> cambios = new ArrayList<>();
        String nuevoTitulo = form.getTitulo().trim();
        if (!evento.getTitulo().equals(nuevoTitulo)) {
            cambios.add("Título: \"" + evento.getTitulo() + "\" → \"" + nuevoTitulo + "\"");
        }
        if (!evento.getFechaHora().equals(nuevaFecha)) {
            cambios.add("Fecha y hora: " + evento.getFechaLarga() + " → "
                    + String.format("%02d/%02d/%d %02d:%02d", nuevaFecha.getDayOfMonth(),
                            nuevaFecha.getMonthValue(), nuevaFecha.getYear(),
                            nuevaFecha.getHour(), nuevaFecha.getMinute()));
        }
        if (!evento.getVenue().getId().equals(nuevoVenue.getId())) {
            cambios.add("Lugar: " + evento.getVenue().getNombreCompleto() + " → "
                    + nuevoVenue.getNombreCompleto());
        }
        if (!evento.getDescripcion().equals(form.getDescripcion().trim())) {
            cambios.add("Se actualizó la descripción del evento");
        }
        return cambios;
    }

    // Regla de HU 16: un evento que ya ocurrió no se puede editar ni cancelar.
    private void exigirEventoNoOcurrido(Evento evento) {
        if (evento.isFinalizado()) {
            throw new IllegalArgumentException(
                    "Un evento que ya ocurrió no se puede editar ni cancelar.");
        }
    }

    @Transactional(readOnly = true)
    public List<Evento> listarParaRevisionAdministrativa() {
        return eventoRepository.buscarParaRevision(List.of(
                EstadoRevisionEvento.PENDIENTE,
                EstadoRevisionEvento.APROBADO,
                EstadoRevisionEvento.CAMBIO_PENDIENTE,
                EstadoRevisionEvento.RECHAZADO));
    }

    @Transactional
    public void aprobarRevision(Long eventoId) {
        Evento evento = obtenerEventoParaRevision(eventoId);
        evento.setEstadoRevision(EstadoRevisionEvento.APROBADO);
        evento.setMotivoRevision(null);
        // La aprobación habilita la publicación; no publica automáticamente.
    }

    @Transactional
    public void rechazarRevision(Long eventoId, String motivo) {
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Escriba el motivo del rechazo.");
        }
        String motivoLimpio = motivo.trim();
        if (motivoLimpio.length() > 1000) {
            throw new IllegalArgumentException(
                    "El motivo no puede superar los 1000 caracteres.");
        }

        Evento evento = obtenerEventoParaRevision(eventoId);
        evento.setEstadoRevision(EstadoRevisionEvento.RECHAZADO);
        evento.setMotivoRevision(motivoLimpio);
        evento.setActivo(false);
    }

    private Evento obtenerEventoParaRevision(Long eventoId) {
        Evento evento = eventoRepository.findById(eventoId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró ese evento."));

        if (evento.isCancelado()) {
            throw new IllegalStateException("No se puede revisar un evento cancelado.");
        }
        if (evento.getEstadoRevision() != EstadoRevisionEvento.PENDIENTE
                && evento.getEstadoRevision() != EstadoRevisionEvento.CAMBIO_PENDIENTE) {
            throw new IllegalStateException(
                    "El evento ya fue revisado o no requiere aprobación.");
        }
        return evento;
    }

    @Transactional
    public int cancelar(Long id, String correoOrganizador) {
        Usuario organizador = usuarioRepository.findByCorreoIgnoreCase(correoOrganizador)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la cuenta del organizador."));

        Evento evento = eventoRepository.findByIdAndOrganizador_Id(id, organizador.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró un evento propio con ese identificador."));

        if (evento.isCancelado()) {
            throw new IllegalArgumentException("El evento ya fue cancelado.");
        }

        exigirEventoNoOcurrido(evento);
        evento.setCancelado(true);
        evento.setActivo(false);
        List<String> compradores = boletoRepository.correosCompradoresDelEvento(evento.getId());
        if (!compradores.isEmpty()) {
            eventPublisher.publishEvent(new EventoCambioEvent(
                    EventoCambioEvent.Tipo.CANCELADO, evento.getTitulo(),
                    evento.getFechaHora(), evento.getVenue().getNombreCompleto(),
                    List.of(), compradores));
        }
        return compradores.size();
    }

    @Transactional(readOnly = true)
    public List<Evento> listarDelOrganizador(String correoOrganizador) {
        Usuario organizador = usuarioRepository.findByCorreoIgnoreCase(correoOrganizador)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la cuenta del organizador."
                ));

        return eventoRepository
                .findByOrganizador_IdAndCanceladoFalseOrderByFechaHoraAsc(organizador.getId());
    }

    // Lista para "Mis eventos": incluye los cancelados, que se muestran con estado "Cancelado".
    @Transactional(readOnly = true)
    public List<Evento> listarTodosDelOrganizador(String correoOrganizador) {
        Usuario organizador = usuarioRepository.findByCorreoIgnoreCase(correoOrganizador)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la cuenta del organizador."));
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

        if (evento.isCancelado()) {
            throw new IllegalStateException("No puedes publicar un evento cancelado.");
        }

        if (evento.getEstadoRevision() == EstadoRevisionEvento.PENDIENTE
                || evento.getEstadoRevision() == EstadoRevisionEvento.CAMBIO_PENDIENTE
                || evento.getEstadoRevision() == EstadoRevisionEvento.RECHAZADO) {
            throw new IllegalStateException(
                    "Este evento necesita aprobación del administrador antes de publicarse.");
        }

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