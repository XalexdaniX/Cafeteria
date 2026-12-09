package com.juanvaldez.pos.service;

import com.juanvaldez.pos.exception.ReglaNegocioException;
import com.juanvaldez.pos.model.*;
import com.juanvaldez.pos.repository.PedidoRepository;
import com.juanvaldez.pos.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final ProductoRepository productoRepository;

    public PedidoService(PedidoRepository pedidoRepository,
                         ProductoRepository productoRepository) {
        this.pedidoRepository = pedidoRepository;
        this.productoRepository = productoRepository;
    }

    public List<Producto> productosActivos() {
        return productoRepository.findByEstadoOrderByNombreAsc(EstadoProducto.ACTIVO);
    }

    /**
     * CU-01: registra un pedido recalculando precios y totales desde la base
     * de datos (nunca confiando en valores enviados por el cliente).
     */
    @Transactional
    public Pedido registrarPedido(Empleado empleadoRegistra, TipoConsumo tipoConsumo,
                                  List<Long> productoIds, List<Integer> cantidades,
                                  List<String> observaciones) {
        if (tipoConsumo == null) {
            throw new ReglaNegocioException("Seleccione el tipo de consumo");
        }
        if (productoIds == null || productoIds.isEmpty()) {
            throw new ReglaNegocioException("El pedido no tiene productos");
        }

        Pedido pedido = new Pedido();
        pedido.setFechaHora(LocalDateTime.now());
        pedido.setEstado(EstadoPedido.REGISTRADO);
        pedido.setTipoConsumo(tipoConsumo);
        pedido.setEmpleadoRegistra(empleadoRegistra);

        BigDecimal total = BigDecimal.ZERO;

        for (int i = 0; i < productoIds.size(); i++) {
            Integer cantidad = (cantidades != null && i < cantidades.size()) ? cantidades.get(i) : null;
            if (cantidad == null || cantidad <= 0) {
                continue;
            }
            Producto producto = productoRepository.findById(productoIds.get(i))
                    .orElseThrow(() -> new ReglaNegocioException("Producto no encontrado"));
            if (producto.getEstado() != EstadoProducto.ACTIVO) {
                throw new ReglaNegocioException("El producto '" + producto.getNombre() + "' no está activo");
            }
            BigDecimal precio = producto.getPrecio();
            BigDecimal subtotal = precio.multiply(BigDecimal.valueOf(cantidad));

            DetallePedido detalle = new DetallePedido();
            detalle.setProducto(producto);
            detalle.setCantidad(cantidad);
            detalle.setPrecioUnitario(precio);
            detalle.setSubtotal(subtotal);
            if (observaciones != null && i < observaciones.size()) {
                String obs = observaciones.get(i);
                detalle.setObservacion(obs == null || obs.isBlank() ? null : obs.trim());
            }
            pedido.addDetalle(detalle);
            total = total.add(subtotal);
        }

        if (pedido.getDetalles().isEmpty()) {
            throw new ReglaNegocioException("Debe agregar al menos un producto con cantidad mayor a cero");
        }

        pedido.setTotal(total);
        return pedidoRepository.save(pedido);
    }

    public Pedido obtener(Long id) {
        return pedidoRepository.findById(id)
                .orElseThrow(() -> new ReglaNegocioException("Pedido no encontrado"));
    }

    public List<Pedido> listarColaBarra() {
        List<EstadoPedido> estados = new ArrayList<>();
        estados.add(EstadoPedido.REGISTRADO);
        estados.add(EstadoPedido.EN_PREPARACION);
        estados.add(EstadoPedido.LISTO);
        return pedidoRepository.findByEstadoInOrderByFechaHoraAsc(estados);
    }

    public List<Pedido> listarTodos() {
        return pedidoRepository.findAllByOrderByFechaHoraDesc();
    }

    /** CU-01: vista de barra -> avanza estados y registra quién prepara. */
    @Transactional
    public void cambiarEstado(Long idPedido, EstadoPedido nuevoEstado, Empleado empleadoPrepara) {
        Pedido pedido = obtener(idPedido);
        if (pedido.getEstado() == EstadoPedido.PAGADO || pedido.getEstado() == EstadoPedido.CANCELADO) {
            throw new ReglaNegocioException("No se puede modificar un pedido pagado o cancelado");
        }
        if (nuevoEstado == EstadoPedido.EN_PREPARACION && pedido.getEmpleadoPrepara() == null) {
            pedido.setEmpleadoPrepara(empleadoPrepara);
        }
        pedido.setEstado(nuevoEstado);
        pedidoRepository.save(pedido);
    }

    @Transactional
    public void cancelar(Long idPedido) {
        Pedido pedido = obtener(idPedido);
        if (pedido.getEstado() == EstadoPedido.PAGADO) {
            throw new ReglaNegocioException("No se puede cancelar un pedido pagado");
        }
        pedido.setEstado(EstadoPedido.CANCELADO);
        pedidoRepository.save(pedido);
    }
}
