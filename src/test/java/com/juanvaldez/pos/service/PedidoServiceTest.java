package com.juanvaldez.pos.service;

import com.juanvaldez.pos.exception.ReglaNegocioException;
import com.juanvaldez.pos.model.*;
import com.juanvaldez.pos.repository.PedidoRepository;
import com.juanvaldez.pos.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private ProductoRepository productoRepository;

    private PedidoService pedidoService;

    @BeforeEach
    void setUp() {
        pedidoService = new PedidoService(pedidoRepository, productoRepository);
    }

    @Test
    void recalculaPreciosYTotalDesdeLaBaseDeDatos() {
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));
        Producto espresso = producto(1L, "Espresso", "7.00", EstadoProducto.ACTIVO);
        Producto capuccino = producto(2L, "Capuccino", "10.00", EstadoProducto.ACTIVO);
        when(productoRepository.findById(1L)).thenReturn(Optional.of(espresso));
        when(productoRepository.findById(2L)).thenReturn(Optional.of(capuccino));

        Pedido pedido = pedidoService.registrarPedido(empleado(), TipoConsumo.EN_TIENDA,
                List.of(1L, 2L), List.of(2, 3), List.of("sin azúcar", "  "));

        assertEquals(new BigDecimal("44.00"), pedido.getTotal());
        assertEquals(2, pedido.getDetalles().size());
        assertEquals(new BigDecimal("14.00"), pedido.getDetalles().get(0).getSubtotal());
        assertEquals(new BigDecimal("30.00"), pedido.getDetalles().get(1).getSubtotal());
        assertEquals(EstadoPedido.REGISTRADO, pedido.getEstado());
        assertEquals("sin azúcar", pedido.getDetalles().get(0).getObservacion());
        assertNull(pedido.getDetalles().get(1).getObservacion());
    }

    @Test
    void ignoraLineasConCantidadCeroONegativa() {
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));
        Producto espresso = producto(1L, "Espresso", "7.00", EstadoProducto.ACTIVO);
        when(productoRepository.findById(1L)).thenReturn(Optional.of(espresso));

        Pedido pedido = pedidoService.registrarPedido(empleado(), TipoConsumo.PARA_LLEVAR,
                List.of(1L), List.of(2), List.of());

        assertEquals(new BigDecimal("14.00"), pedido.getTotal());
    }

    @Test
    void rechazaProductosInactivos() {
        Producto inactivo = producto(1L, "Espresso", "7.00", EstadoProducto.INACTIVO);
        when(productoRepository.findById(1L)).thenReturn(Optional.of(inactivo));

        assertThrows(ReglaNegocioException.class, () -> pedidoService.registrarPedido(
                empleado(), TipoConsumo.EN_TIENDA, List.of(1L), List.of(1), List.of()));
    }

    @Test
    void rechazaPedidoSinProductosValidos() {
        assertThrows(ReglaNegocioException.class, () -> pedidoService.registrarPedido(
                empleado(), TipoConsumo.EN_TIENDA, List.of(1L), List.of(0), List.of()));
    }

    @Test
    void rechazaPedidoSinTipoConsumo() {
        assertThrows(ReglaNegocioException.class, () -> pedidoService.registrarPedido(
                empleado(), null, List.of(1L), List.of(1), List.of()));
    }

    private Producto producto(Long id, String nombre, String precio, EstadoProducto estado) {
        Producto producto = new Producto();
        producto.setIdProducto(id);
        producto.setNombre(nombre);
        producto.setPrecio(new BigDecimal(precio));
        producto.setEstado(estado);
        Categoria categoria = new Categoria("Pruebas");
        categoria.setIdCategoria(1L);
        producto.setCategoria(categoria);
        return producto;
    }

    private Empleado empleado() {
        Empleado empleado = new Empleado();
        empleado.setIdEmpleado(1L);
        empleado.setNombres("Cajero");
        empleado.setApellidos("Prueba");
        empleado.setEstado(EstadoEmpleado.ACTIVO);
        return empleado;
    }
}
