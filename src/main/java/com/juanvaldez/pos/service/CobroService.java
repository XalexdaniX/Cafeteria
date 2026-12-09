package com.juanvaldez.pos.service;

import com.juanvaldez.pos.dto.ResultadoCobro;
import com.juanvaldez.pos.exception.ReglaNegocioException;
import com.juanvaldez.pos.model.*;
import com.juanvaldez.pos.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class CobroService {

    private final PedidoRepository pedidoRepository;
    private final MedioPagoRepository medioPagoRepository;
    private final CobroRepository cobroRepository;
    private final ComprobanteVentaRepository comprobanteRepository;
    private final CajaService cajaService;
    private final InventarioService inventarioService;

    public CobroService(PedidoRepository pedidoRepository,
                        MedioPagoRepository medioPagoRepository,
                        CobroRepository cobroRepository,
                        ComprobanteVentaRepository comprobanteRepository,
                        CajaService cajaService,
                        InventarioService inventarioService) {
        this.pedidoRepository = pedidoRepository;
        this.medioPagoRepository = medioPagoRepository;
        this.cobroRepository = cobroRepository;
        this.comprobanteRepository = comprobanteRepository;
        this.cajaService = cajaService;
        this.inventarioService = inventarioService;
    }

    /**
     * CU-02: confirmar cobro + generar comprobante + descontar inventario
     * (CU-04) dentro de una única transacción.
     */
    @Transactional
    public ResultadoCobro cobrar(Long idPedido, Long idMedioPago, BigDecimal montoRecibido,
                                 String referenciaOperacion, TipoComprobante tipoComprobante,
                                 String documentoCliente, String nombreCliente, Empleado empleado) {

        CajaDiaria caja = cajaService.obtenerCajaAbiertaParaCobro();
        Pedido pedido = pedidoRepository.findById(idPedido)
                .orElseThrow(() -> new ReglaNegocioException("Pedido no encontrado"));

        if (pedido.getEstado() == EstadoPedido.PAGADO || cobroRepository.existsByPedidoIdPedido(idPedido)) {
            throw new ReglaNegocioException("El pedido ya fue cobrado");
        }
        if (pedido.getEstado() == EstadoPedido.CANCELADO) {
            throw new ReglaNegocioException("No se puede cobrar un pedido cancelado");
        }

        MedioPago medioPago = medioPagoRepository.findById(idMedioPago)
                .orElseThrow(() -> new ReglaNegocioException("Medio de pago no encontrado"));

        BigDecimal total = pedido.getTotal();
        BigDecimal vuelto = BigDecimal.ZERO;
        String referencia = null;

        if (medioPago.getNombre() == NombreMedioPago.EFECTIVO) {
            if (montoRecibido == null) {
                throw new ReglaNegocioException("Ingrese el monto recibido en efectivo");
            }
            if (montoRecibido.compareTo(total) < 0) {
                throw new ReglaNegocioException("El monto recibido es menor que el total a pagar");
            }
            vuelto = montoRecibido.subtract(total);
        } else {
            if (referenciaOperacion == null || referenciaOperacion.isBlank()) {
                throw new ReglaNegocioException("Ingrese el código de referencia de la operación Izipay");
            }
            referencia = referenciaOperacion.trim();
        }

        Cobro cobro = new Cobro();
        cobro.setFechaHora(LocalDateTime.now());
        cobro.setMonto(total);
        cobro.setVuelto(vuelto);
        cobro.setReferenciaOperacion(referencia);
        cobro.setEstado(EstadoCobro.APROBADO);
        cobro.setPedido(pedido);
        cobro.setMedioPago(medioPago);
        cobro.setCaja(caja);
        cobro = cobroRepository.save(cobro);

        generarComprobante(cobro, tipoComprobante, documentoCliente, nombreCliente);

        pedido.setEstado(EstadoPedido.PAGADO);
        pedidoRepository.save(pedido);

        List<String> advertencias = inventarioService.descontarPorVenta(pedido, empleado);

        return new ResultadoCobro(cobro, advertencias);
    }

    private void generarComprobante(Cobro cobro, TipoComprobante tipo,
                                    String documentoCliente, String nombreCliente) {
        if (tipo == null) {
            throw new ReglaNegocioException("Seleccione el tipo de comprobante");
        }
        String serie = tipo == TipoComprobante.BOLETA ? "B001" : "F001";
        int numero = comprobanteRepository
                .findTopBySerieAndTipoOrderByNumeroDesc(serie, tipo)
                .map(c -> c.getNumero() + 1)
                .orElse(1);

        ComprobanteVenta comprobante = new ComprobanteVenta();
        comprobante.setSerie(serie);
        comprobante.setNumero(numero);
        comprobante.setTipo(tipo);
        comprobante.setDocumentoCliente(documentoCliente == null || documentoCliente.isBlank()
                ? null : documentoCliente.trim());
        comprobante.setNombreCliente(nombreCliente == null || nombreCliente.isBlank()
                ? null : nombreCliente.trim());
        comprobante.setFechaEmision(LocalDateTime.now());
        comprobante.setTotal(cobro.getMonto());
        comprobante.setCobro(cobro);
        comprobanteRepository.save(comprobante);
    }

    public ComprobanteVenta comprobanteDeCobro(Long idCobro) {
        return comprobanteRepository.findByCobroIdCobro(idCobro)
                .orElseThrow(() -> new ReglaNegocioException("Comprobante no encontrado"));
    }

    public Cobro obtenerCobro(Long idCobro) {
        return cobroRepository.findById(idCobro)
                .orElseThrow(() -> new ReglaNegocioException("Cobro no encontrado"));
    }

    public List<MedioPago> listarMediosPago() {
        return medioPagoRepository.findAll();
    }
}
