package com.juanvaldez.pos.service;

import com.juanvaldez.pos.exception.ReglaNegocioException;
import com.juanvaldez.pos.model.*;
import com.juanvaldez.pos.repository.InsumoRepository;
import com.juanvaldez.pos.repository.MovimientoInventarioRepository;
import com.juanvaldez.pos.repository.ProductoInsumoRepository;
import com.juanvaldez.pos.repository.ProveedorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventarioServiceTest {

    @Mock private InsumoRepository insumoRepository;
    @Mock private MovimientoInventarioRepository movimientoRepository;
    @Mock private ProductoInsumoRepository productoInsumoRepository;
    @Mock private ProveedorRepository proveedorRepository;

    private InventarioService inventarioService;
    private Empleado empleado;

    @BeforeEach
    void setUp() {
        inventarioService = new InventarioService(insumoRepository, movimientoRepository,
                productoInsumoRepository, proveedorRepository);
        empleado = new Empleado();
        empleado.setIdEmpleado(1L);
        empleado.setNombres("Barista");
        empleado.setApellidos("Prueba");
    }

    @Test
    void descuentaSegunRecetaCuandoHayStockSuficiente() {
        Insumo granos = insumo(1L, "Granos", "500", "100");
        prepararRecetaYVenta(granos, "100", 2);

        List<String> advertencias = inventarioService.descontarPorVenta(pedidoVenta(2), empleado);

        assertTrue(advertencias.isEmpty());
        assertEquals(0, granos.getStockActual().compareTo(new BigDecimal("300")));

        MovimientoInventario movimiento = capturarMovimiento();
        assertEquals(TipoMovimiento.SALIDA_VENTA, movimiento.getTipo());
        assertEquals(0, movimiento.getCantidad().compareTo(new BigDecimal("200")));
        assertTrue(movimiento.getMotivo().contains("#9"));
    }

    @Test
    void descuentaHastaCeroYAdvierteCuandoFaltaStock() {
        Insumo granos = insumo(1L, "Granos", "150", "100");
        prepararRecetaYVenta(granos, "100", 2);

        List<String> advertencias = inventarioService.descontarPorVenta(pedidoVenta(2), empleado);

        assertEquals(1, advertencias.size());
        assertTrue(advertencias.get(0).contains("faltaron 50"));
        assertEquals(0, granos.getStockActual().compareTo(BigDecimal.ZERO));
        assertEquals(0, capturarMovimiento().getCantidad().compareTo(new BigDecimal("150")));
        assertTrue(granos.getStockActual().compareTo(BigDecimal.ZERO) >= 0);
    }

    @Test
    void stockExactoDejaCeroSinAdvertencia() {
        Insumo granos = insumo(1L, "Granos", "200", "100");
        prepararRecetaYVenta(granos, "100", 2);

        List<String> advertencias = inventarioService.descontarPorVenta(pedidoVenta(2), empleado);

        assertTrue(advertencias.isEmpty());
        assertEquals(0, granos.getStockActual().compareTo(BigDecimal.ZERO));
    }

    @Test
    void entradaAumentaStockYRegistraMovimiento() {
        Insumo granos = insumo(1L, "Granos", "100", "50");
        when(insumoRepository.findById(1L)).thenReturn(Optional.of(granos));
        when(insumoRepository.save(any(Insumo.class))).thenAnswer(inv -> inv.getArgument(0));
        when(movimientoRepository.save(any(MovimientoInventario.class))).thenAnswer(inv -> inv.getArgument(0));

        inventarioService.registrarEntrada(1L, new BigDecimal("25.5"), null, "Factura 001", empleado);

        assertEquals(0, granos.getStockActual().compareTo(new BigDecimal("125.5")));
        MovimientoInventario movimiento = capturarMovimiento();
        assertEquals(TipoMovimiento.ENTRADA, movimiento.getTipo());
        assertEquals(0, movimiento.getCantidad().compareTo(new BigDecimal("25.5")));
        assertNull(movimiento.getProveedor());
    }

    @Test
    void mermaNoPuedeSuperarStock() {
        Insumo granos = insumo(1L, "Granos", "100", "50");
        when(insumoRepository.findById(1L)).thenReturn(Optional.of(granos));

        assertThrows(ReglaNegocioException.class, () -> inventarioService.registrarMerma(
                1L, new BigDecimal("150"), "Derrame", empleado));
        assertEquals(0, granos.getStockActual().compareTo(new BigDecimal("100")));
        verify(movimientoRepository, never()).save(any());
    }

    @Test
    void ajusteFijaStockObjetivoYRegistraDiferencia() {
        Insumo granos = insumo(1L, "Granos", "100", "50");
        when(insumoRepository.findById(1L)).thenReturn(Optional.of(granos));
        when(insumoRepository.save(any(Insumo.class))).thenAnswer(inv -> inv.getArgument(0));
        when(movimientoRepository.save(any(MovimientoInventario.class))).thenAnswer(inv -> inv.getArgument(0));

        inventarioService.registrarAjuste(1L, new BigDecimal("80"), "Conteo físico", empleado);

        assertEquals(0, granos.getStockActual().compareTo(new BigDecimal("80")));
        MovimientoInventario movimiento = capturarMovimiento();
        assertEquals(TipoMovimiento.AJUSTE, movimiento.getTipo());
        assertEquals(0, movimiento.getCantidad().compareTo(new BigDecimal("20")));
    }

    @Test
    void alertaCuandoStockIgualOMenorAlMinimo() {
        assertTrue(insumo(1L, "A", "100", "100").enAlerta());
        assertTrue(insumo(1L, "A", "50", "100").enAlerta());
        assertFalse(insumo(1L, "A", "150", "100").enAlerta());
    }

    private void prepararRecetaYVenta(Insumo insumo, String cantidadReceta, int cantidadVenta) {
        Producto producto = new Producto();
        producto.setIdProducto(1L);
        producto.setNombre("Capuccino");

        ProductoInsumo receta = new ProductoInsumo();
        receta.setProducto(producto);
        receta.setInsumo(insumo);
        receta.setCantidadRequerida(new BigDecimal(cantidadReceta));

        when(productoInsumoRepository.findByProductoIdProducto(1L)).thenReturn(List.of(receta));
        when(insumoRepository.findById(1L)).thenReturn(Optional.of(insumo));
        when(insumoRepository.save(any(Insumo.class))).thenAnswer(inv -> inv.getArgument(0));
        when(movimientoRepository.save(any(MovimientoInventario.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private Pedido pedidoVenta(int cantidad) {
        Producto producto = new Producto();
        producto.setIdProducto(1L);
        producto.setNombre("Capuccino");

        DetallePedido detalle = new DetallePedido();
        detalle.setProducto(producto);
        detalle.setCantidad(cantidad);
        detalle.setPrecioUnitario(new BigDecimal("10.00"));
        detalle.setSubtotal(new BigDecimal("20.00"));

        Pedido pedido = new Pedido();
        pedido.setIdPedido(9L);
        pedido.addDetalle(detalle);
        return pedido;
    }

    private Insumo insumo(Long id, String nombre, String stock, String minimo) {
        Insumo insumo = new Insumo();
        insumo.setIdInsumo(id);
        insumo.setNombre(nombre);
        insumo.setUnidadMedida(UnidadMedida.g);
        insumo.setStockActual(new BigDecimal(stock));
        insumo.setStockMinimo(new BigDecimal(minimo));
        return insumo;
    }

    private MovimientoInventario capturarMovimiento() {
        ArgumentCaptor<MovimientoInventario> captor = ArgumentCaptor.forClass(MovimientoInventario.class);
        verify(movimientoRepository).save(captor.capture());
        return captor.getValue();
    }
}
