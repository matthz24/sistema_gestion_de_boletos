package com.eventicket.service;

import com.eventicket.datos.BoletoCompraView;
import com.eventicket.datos.BoletoDetalleView;
import com.eventicket.datos.CompraDetalleView;
import com.eventicket.datos.EventoCompraView;
import com.eventicket.datos.CompraConfirmacionView;
import com.eventicket.datos.CompraHistorialView;
import com.eventicket.datos.PagoTarjetaForm;
import com.eventicket.domain.Boleto;
import com.eventicket.domain.Compra;
import com.eventicket.domain.Evento;
import com.eventicket.domain.TipoEntrada;
import com.eventicket.domain.Usuario;
import com.eventicket.eventos.CompraConfirmadaEvent;
import com.eventicket.repository.BoletoRepository;
import com.eventicket.repository.CompraRepository;
import com.eventicket.repository.TipoEntradaRepository;
import com.eventicket.repository.UsuarioRepository;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PagoService {

    private final CarritoService carritoService;
    private final TipoEntradaRepository tipoEntradaRepository;
    private final UsuarioRepository usuarioRepository;
    private final CompraRepository compraRepository;
    private final BoletoRepository boletoRepository;
    private final ApplicationEventPublisher eventPublisher;

    // Los pagos son simulados y se registran ya aprobados.
    private static final String ESTADO_PAGO = "Pagada";
    private static final Locale ES = Locale.forLanguageTag("es-CR");
    private static final DateTimeFormatter FECHA_EVENTO
            = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM · HH:mm", ES);
    private static final DateTimeFormatter FECHA_COMPRA
            = DateTimeFormatter.ofPattern("dd MMM yyyy", ES);

    @Transactional
    public String procesarCompra(
            HttpSession session, String correoComprador, PagoTarjetaForm form) {
        synchronized (session) {
            return procesarCompraSincronizada(session, correoComprador, form);
        }
    }

    private String procesarCompraSincronizada(
            HttpSession session, String correoComprador, PagoTarjetaForm form) {
        validarDatosTarjeta(form);

        Map<Long, Integer> carrito = new TreeMap<>(carritoService.obtenerCantidades(session));
        if (carrito.isEmpty()) {
            throw new IllegalArgumentException("Tu carrito está vacío.");
        }

        Usuario comprador = usuarioRepository.findByCorreoIgnoreCase(correoComprador)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la cuenta del comprador."));

        List<LineaCompra> lineas = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;

        // El bloqueo evita vender las mismas unidades en dos compras simultáneas.
        for (Map.Entry<Long, Integer> seleccion : carrito.entrySet()) {
            TipoEntrada tipo = tipoEntradaRepository.buscarParaCompra(seleccion.getKey())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Una categoría de boleto ya no está disponible."));
            Evento evento = tipo.getEvento();
            int cantidad = seleccion.getValue();
            int disponibles = tipo.getCantidad() == null ? 0 : tipo.getCantidad();

            if (!evento.isActivo()) {
                throw new IllegalArgumentException(
                        "El evento " + evento.getTitulo() + " ya no está disponible.");
            }
            if (!evento.getFechaHora().isAfter(LocalDateTime.now())) {
                throw new IllegalArgumentException(
                        "El evento " + evento.getTitulo() + " ya pasó.");
            }
            if (cantidad < 1 || cantidad > 10 || cantidad > disponibles) {
                throw new IllegalArgumentException(
                        "Ya no hay suficientes unidades de " + tipo.getNombre() + ".");
            }

            BigDecimal importe = tipo.getPrecio().multiply(BigDecimal.valueOf(cantidad));
            subtotal = subtotal.add(importe);
            lineas.add(new LineaCompra(tipo, cantidad));
        }

        BigDecimal cargoServicio = subtotal.multiply(new BigDecimal("0.05"))
                .setScale(0, RoundingMode.HALF_UP);
        String codigoOrden = "ENT-" + LocalDateTime.now().getYear() + "-"
                + UUID.randomUUID().toString().replace("-", "")
                        .substring(0, 10).toUpperCase();

        Compra compra = new Compra();
        compra.setCodigoOrden(codigoOrden);
        compra.setComprador(comprador);
        compra.setFechaCompra(LocalDateTime.now());
        compra.setTotal(subtotal.add(cargoServicio));
        compra.setMetodoPago("TARJETA_SIMULADA");
        String numero = form.getNumero().replaceAll("\\s", "");
        compra.setTarjetaUltimos4(numero.substring(numero.length() - 4));

        int consecutivoBoleto = 1;
        for (LineaCompra linea : lineas) {
            TipoEntrada tipo = linea.tipoEntrada();
            tipo.setCantidad(tipo.getCantidad() - linea.cantidad());

            for (int i = 0; i < linea.cantidad(); i++) {
                Boleto boleto = new Boleto();
                boleto.setCodigo(codigoOrden + "-" + String.format("%03d", consecutivoBoleto++));
                boleto.setCodigoQr(UUID.randomUUID().toString());
                boleto.setTipoEntrada(tipo);
                compra.agregarBoleto(boleto);
            }
        }

        // Al ser una simulación, la compra se marca completada sin contactar una pasarela.
        compraRepository.saveAndFlush(compra);
        List<BoletoCompraView> boletosConfirmacion = compra.getBoletos().stream()
                .map(boleto -> {
                    Evento evento = boleto.getTipoEntrada().getEvento();
                    return new BoletoCompraView(
                            boleto.getCodigo(), boleto.getCodigoQr(), evento.getTitulo(),
                            boleto.getTipoEntrada().getNombre(), evento.getFechaHora(),
                            evento.getVenue().getNombreCompleto());
                })
                .toList();
        CompraConfirmacionView confirmacion = new CompraConfirmacionView(
                compra.getCodigoOrden(), compra.getFechaCompra(), compra.getTotal(),
                comprador.getNombreCompleto(), comprador.getCorreo(), boletosConfirmacion);
        eventPublisher.publishEvent(new CompraConfirmadaEvent(confirmacion));
        carritoService.limpiar(session);
        return codigoOrden;
    }

    @Transactional(readOnly = true)
    public CompraConfirmacionView buscarConfirmacion(String codigoOrden, String correo) {
        Usuario comprador = buscarComprador(correo);
        Compra compra = compraRepository
                .findByCodigoOrdenAndComprador_Id(codigoOrden, comprador.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró esa compra para tu cuenta."));

        List<BoletoCompraView> boletos = compra.getBoletos().stream()
                .map(boleto -> {
                    Evento evento = boleto.getTipoEntrada().getEvento();
                    return new BoletoCompraView(
                            boleto.getCodigo(), boleto.getCodigoQr(), evento.getTitulo(),
                            boleto.getTipoEntrada().getNombre(), evento.getFechaHora(),
                            evento.getVenue().getNombreCompleto());
                })
                .toList();

        return new CompraConfirmacionView(compra.getCodigoOrden(), compra.getFechaCompra(),
                compra.getTotal(), comprador.getNombreCompleto(), comprador.getCorreo(), boletos);
    }

    @Transactional(readOnly = true)
    public List<CompraHistorialView> listarCompras(String correo) {
        Usuario comprador = buscarComprador(correo);
        return compraRepository.findByComprador_IdOrderByFechaCompraDesc(comprador.getId())
                .stream()
                .map(compra -> new CompraHistorialView(
                        compra.getCodigoOrden(), compra.getFechaCompra(), compra.getTotal(),
                        compra.getBoletos().size(),
                        compra.getBoletos().stream()
                                .map(b -> b.getTipoEntrada().getEvento().getTitulo())
                                .distinct()
                                .collect(Collectors.joining(", ")),
                        ESTADO_PAGO))
                .toList();
    }

    // Detalle de compra (HU 11): boletos agrupados por evento, con QR y estado del pago.
    @Transactional(readOnly = true)
    public CompraDetalleView buscarDetalle(String codigoOrden, String correo) {
        Usuario comprador = buscarComprador(correo);
        Compra compra = compraRepository
                .findByCodigoOrdenAndComprador_Id(codigoOrden, comprador.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró esa compra para tu cuenta."));

        // Cada categoría distinta recibe un color para diferenciar sus boletos.
        Map<String, Integer> colores = new LinkedHashMap<>();
        Map<Long, List<BoletoDetalleView>> boletosPorEvento = new LinkedHashMap<>();
        Map<Long, Evento> eventos = new LinkedHashMap<>();
        for (Boleto boleto : compra.getBoletos()) {
            TipoEntrada tipo = boleto.getTipoEntrada();
            Evento evento = tipo.getEvento();
            int color = colores.computeIfAbsent(tipo.getNombre(), n -> colores.size());
            eventos.putIfAbsent(evento.getId(), evento);
            boletosPorEvento.computeIfAbsent(evento.getId(), k -> new ArrayList<>())
                    .add(new BoletoDetalleView(boleto.getCodigo(), boleto.getCodigoQr(),
                            tipo.getNombre(), tipo.getDescripcion(), color % 4));
        }
        List<EventoCompraView> grupos = new ArrayList<>();
        for (Map.Entry<Long, List<BoletoDetalleView>> entrada : boletosPorEvento.entrySet()) {
            Evento evento = eventos.get(entrada.getKey());
            grupos.add(new EventoCompraView(evento.getTitulo(),
                    capitalizar(FECHA_EVENTO.format(evento.getFechaHora())),
                    evento.getVenue().getNombreCompleto(), entrada.getValue()));
        }
        return new CompraDetalleView(compra.getCodigoOrden(),
                FECHA_COMPRA.format(compra.getFechaCompra()), compra.getTotal(),
                comprador.getNombreCompleto(), ESTADO_PAGO,
                compra.getBoletos().size(), grupos);
    }

    private String capitalizar(String texto) {
        return texto.isEmpty() ? texto : Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

    @Transactional(readOnly = true)
    public boolean perteneceAlComprador(String codigoQr, String correo) {
        return boletoRepository
                .existsByCodigoQrAndCompra_Comprador_CorreoIgnoreCase(codigoQr, correo);
    }

    private Usuario buscarComprador(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la cuenta del comprador."));
    }

    private void validarDatosTarjeta(PagoTarjetaForm form) {
        String numero = form.getNumero().replaceAll("\\s", "");
        if (numero.length() < 13 || numero.length() > 19 || !pasaLuhn(numero)) {
            throw new IllegalArgumentException(
                    "El número de tarjeta de prueba no es válido.");
        }

        String[] partes = form.getVencimiento().split("/");
        YearMonth vencimiento = YearMonth.of(
                2000 + Integer.parseInt(partes[1]), Integer.parseInt(partes[0]));
        if (vencimiento.isBefore(YearMonth.now())) {
            throw new IllegalArgumentException("La tarjeta está vencida.");
        }
    }

    private boolean pasaLuhn(String numero) {
        int suma = 0;
        boolean duplicar = false;
        for (int i = numero.length() - 1; i >= 0; i--) {
            int digito = numero.charAt(i) - '0';
            if (duplicar) {
                digito *= 2;
                if (digito > 9) digito -= 9;
            }
            suma += digito;
            duplicar = !duplicar;
        }
        return suma % 10 == 0;
    }

    private record LineaCompra(TipoEntrada tipoEntrada, int cantidad) {
    }
}