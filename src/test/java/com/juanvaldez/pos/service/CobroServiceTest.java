package com.juanvaldez.pos.service;

import com.juanvaldez.pos.dto.ResultadoCobro;
import com.juanvaldez.pos.exception.ReglaNegocioException;
import com.juanvaldez.pos.model.*;
import com.juanvaldez.pos.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CobroServiceTest {

    @Mock private PedidoRepository pedidoRepository;
    @Mock private MedioPagoRepository medioPagoRepository;
    @Mock private CobroRepository cobroRepository;
    @Mock private ComprobanteVentaRepository comprobanteRepository;
    @Mock private CajaService cajaService;
    @Mock private InventarioService inventarioService;

    private CobroService cobroService;
    private Empleado empleado;

    @BeforeEach
    void setUp() {
        cobroService = new CobroService(pedidoRepository, medioPagoRepository, cobroRepository,
                comprobanteRepository, cajaService, inventarioService);
        empleado = empleado();
    }

    @Test
    void cobroEnEfectivoCalculaVueltoYDescuentaInventario() {
        Pedido pedido = pedido("20.00");
        stubCobroBase(pedido, medio(NombreMedioPago.EFECTIVO));
        stubComprobanteVacio();

        ResultadoCobro resultado = cobroService.cobrar(1L, 1L, new BigDecimal("50.00"),
                null, TipoComprobante.BOLETA, "12345678", "Cliente Prueba", empleado);

        assertEquals(new BigDecimal("30.00"), resultado.getCobro().getVuelto());
        assertEquals(EstadoCobro.APROBADO, resultado.getCobro().getEstado());
        assertEquals(EstadoPedido.PAGADO, pedido.getEstado());
        verify(pedidoRepository).save(pedido);
        verify(inventarioService).descontarPorVenta(pedido, empleado);
    }

    @Test
    void rechazaEfectivoInsuficiente() {
        Pedido pedido = pedido("20.00");
        stubHastaMedioPago(pedido, medio(NombreMedioPago.EFECTIVO));

        assertThrows(ReglaNegocioException.class, () -> cobroService.cobrar(1L, 1L,
                new BigDecimal("19.99"), null, TipoComprobante.BOLETA, null, null, empleado));
        verify(cobroRepository, never()).save(any());
    }

    @Test
    void exigeMontoRecibidoEnEfectivo() {
        Pedido pedido = pedido("20.00");
        stubHastaMedioPago(pedido, medio(NombreMedioPago.EFECTIVO));

        assertThrows(ReglaNegocioException.class, () -> cobroService.cobrar(1L, 1L,
                null, null, TipoComprobante.BOLETA, null, null, empleado));
    }

    @Test
    void izipayExigeReferenciaDeOperacion() {
        Pedido pedido = pedido("20.00");
        stubHastaMedioPago(pedido, medio(NombreMedioPago.TARJETA_IZIPAY));

        assertThrows(ReglaNegocioException.class, () -> cobroService.cobrar(1L, 1L,
                null, "   ", TipoComprobante.BOLETA, null, null, empleado));
    }

    @Test
    void izipayRegistraReferenciaYNoCalculaVuelto() {
        Pedido pedido = pedido("20.00");
        stubCobroBase(pedido, medio(NombreMedioPago.TARJETA_IZIPAY));
        stubComprobanteVacio();

        ResultadoCobro resultado = cobroService.cobrar(1L, 1L, null,
                "  IZP-998877  ", TipoComprobante.FACTURA, "20123456789", "Empresa SAC", empleado);

        assertEquals("IZP-998877", resultado.getCobro().getReferenciaOperacion());
        assertEquals(0, resultado.getCobro().getVuelto().compareTo(BigDecimal.ZERO));

        ArgumentCaptor<ComprobanteVenta> captor = ArgumentCaptor.forClass(ComprobanteVenta.class);
        verify(comprobanteRepository).save(captor.capture());
        assertEquals("F001", captor.getValue().getSerie());
        assertEquals(TipoComprobante.FACTURA, captor.getValue().getTipo());
        assertEquals(1, captor.getValue().getNumero());
    }

    @Test
    void generaCorrelativoSiguienteAlUltimoComprobante() {
        Pedido pedido = pedido("20.00");
        stubCobroBase(pedido, medio(NombreMedioPago.EFECTIVO));

        ComprobanteVenta anterior = new ComprobanteVenta();
        anterior.setSerie("B001");
        anterior.setNumero(7);
        anterior.setTipo(TipoComprobante.BOLETA);
        when(comprobanteRepository.findTopBySerieAndTipoOrderByNumeroDesc("B001", TipoComprobante.BOLETA))
                .thenReturn(Optional.of(anterior));
        when(comprobanteRepository.save(any(ComprobanteVenta.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        cobroService.cobrar(1L, 1L, new BigDecimal("20.00"), null,
                TipoComprobante.BOLETA, null, null, empleado);

        ArgumentCaptor<ComprobanteVenta> captor = ArgumentCaptor.forClass(ComprobanteVenta.class);
        verify(comprobanteRepository).save(captor.capture());
        assertEquals(8, captor.getValue().getNumero());
    }

    @Test
    void rechazaPedidoYaPagado() {
        Pedido pedido = pedido("20.00");
        pedido.setEstado(EstadoPedido.PAGADO);
        when(cajaService.obtenerCajaAbiertaParaCobro()).thenReturn(caja());
        when(pedidoRepository.findById(1L)).thenReturn(Optional.of(pedido));

        assertThrows(ReglaNegocioException.class, () -> cobroService.cobrar(1L, 1L,
                new BigDecimal("20.00"), null, TipoComprobante.BOLETA, null, null, empleado));
        verify(cobroRepository, never()).save(any());
    }

    @Test
    void rechazaPedidoCancelado() {
        Pedido pedido = pedido("20.00");
        pedido.setEstado(EstadoPedido.CANCELADO);
        when(cajaService.obtenerCajaAbiertaParaCobro()).thenReturn(caja());
        when(pedidoRepository.findById(1L)).thenReturn(Optional.of(pedido));
        when(cobroRepository.existsByPedidoIdPedido(1L)).thenReturn(false);

        assertThrows(ReglaNegocioException.class, () -> cobroService.cobrar(1L, 1L,
                new BigDecimal("20.00"), null, TipoComprobante.BOLETA, null, null, empleado));
    }

    @Test
    void noCobraSinCajaAbierta() {
        when(cajaService.obtenerCajaAbiertaParaCobro())
                .thenThrow(new ReglaNegocioException("No hay una caja abierta."));

        assertThrows(ReglaNegocioException.class, () -> cobroService.cobrar(1L, 1L,
                new BigDecimal("20.00"), null, TipoComprobante.BOLETA, null, null, empleado));
        verify(pedidoRepository, never()).findById(any());
    }

    private void stubHastaMedioPago(Pedido pedido, MedioPago medio) {
        when(cajaService.obtenerCajaAbiertaParaCobro()).thenReturn(caja());
        when(pedidoRepository.findById(1L)).thenReturn(Optional.of(pedido));
        when(cobroRepository.existsByPedidoIdPedido(1L)).thenReturn(false);
        when(medioPagoRepository.findById(1L)).thenReturn(Optional.of(medio));
    }

    private void stubCobroBase(Pedido pedido, MedioPago medio) {
        stubHastaMedioPago(pedido, medio);
        when(cobroRepository.save(any(Cobro.class))).thenAnswer(inv -> inv.getArgument(0));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));
        when(inventarioService.descontarPorVenta(any(Pedido.class), any(Empleado.class)))
                .thenReturn(List.of());
    }

    private void stubComprobanteVacio() {
        when(comprobanteRepository.findTopBySerieAndTipoOrderByNumeroDesc(any(), any()))
                .thenReturn(Optional.empty());
        when(comprobanteRepository.save(any(ComprobanteVenta.class)))
                .thenAnswer(inv -> inv.getArgument(0));
    }

    private Pedido pedido(String total) {
        Pedido pedido = new Pedido();
        pedido.setIdPedido(1L);
        pedido.setEstado(EstadoPedido.REGISTRADO);
        pedido.setTipoConsumo(TipoConsumo.EN_TIENDA);
        pedido.setTotal(new BigDecimal(total));
        pedido.setFechaHora(LocalDateTime.now());
        pedido.setEmpleadoRegistra(empleado());
        return pedido;
    }

    private MedioPago medio(NombreMedioPago nombre) {
        MedioPago medio = new MedioPago();
        medio.setIdMedioPago(1L);
        medio.setNombre(nombre);
        return medio;
    }

    private CajaDiaria caja() {
        CajaDiaria caja = new CajaDiaria();
        caja.setIdCaja(1L);
        caja.setEstado(EstadoCaja.ABIERTA);
        caja.setMontoInicial(BigDecimal.ZERO);
        return caja;
    }

    private Empleado empleado() {
        Empleado empleado = new Empleado();
        empleado.setIdEmpleado(1L);
        empleado.setNombres("Cajero");
        empleado.setApellidos("Prueba");
        return empleado;
    }
}
