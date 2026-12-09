package com.juanvaldez.pos.service;

import com.juanvaldez.pos.exception.ReglaNegocioException;
import com.juanvaldez.pos.model.*;
import com.juanvaldez.pos.repository.InsumoRepository;
import com.juanvaldez.pos.repository.MovimientoInventarioRepository;
import com.juanvaldez.pos.repository.ProductoInsumoRepository;
import com.juanvaldez.pos.repository.ProveedorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class InventarioService {

    private static final int ESCALA = 3;

    private final InsumoRepository insumoRepository;
    private final MovimientoInventarioRepository movimientoRepository;
    private final ProductoInsumoRepository productoInsumoRepository;
    private final ProveedorRepository proveedorRepository;

    public InventarioService(InsumoRepository insumoRepository,
                             MovimientoInventarioRepository movimientoRepository,
                             ProductoInsumoRepository productoInsumoRepository,
                             ProveedorRepository proveedorRepository) {
        this.insumoRepository = insumoRepository;
        this.movimientoRepository = movimientoRepository;
        this.productoInsumoRepository = productoInsumoRepository;
        this.proveedorRepository = proveedorRepository;
    }

    public List<Insumo> listarInsumos() {
        return insumoRepository.findAllByOrderByNombreAsc();
    }

    public List<Proveedor> listarProveedores() {
        return proveedorRepository.findAllByOrderByRazonSocialAsc();
    }

    @Transactional
    public Proveedor crearProveedor(String razonSocial, String ruc, String contacto) {
        if (razonSocial == null || razonSocial.isBlank()) {
            throw new ReglaNegocioException("La razón social es obligatoria");
        }
        if (ruc == null || ruc.isBlank()) {
            throw new ReglaNegocioException("El RUC es obligatorio");
        }
        Proveedor proveedor = new Proveedor();
        proveedor.setRazonSocial(razonSocial.trim());
        proveedor.setRuc(ruc.trim());
        proveedor.setContacto(contacto == null || contacto.isBlank() ? null : contacto.trim());
        return proveedorRepository.save(proveedor);
    }

    /** Alertas dinámicas: stockActual <= stockMinimo (sin duplicados por definición). */
    public List<Insumo> listarAlertas() {
        return insumoRepository.findAllByOrderByNombreAsc().stream()
                .filter(Insumo::enAlerta)
                .toList();
    }

    public Insumo obtener(Long id) {
        return insumoRepository.findById(id)
                .orElseThrow(() -> new ReglaNegocioException("Insumo no encontrado"));
    }

    public List<MovimientoInventario> kardex(Long idInsumo) {
        return movimientoRepository.findByInsumoIdInsumoOrderByFechaHoraDesc(idInsumo);
    }

    public List<MovimientoInventario> ultimosMovimientos() {
        return movimientoRepository.findTop100ByOrderByFechaHoraDesc();
    }

    @Transactional
    public void registrarEntrada(Long idInsumo, BigDecimal cantidad, Long idProveedor,
                                 String motivo, Empleado empleado) {
        validarCantidad(cantidad);
        Insumo insumo = obtener(idInsumo);
        BigDecimal nuevo = insumo.getStockActual().add(cantidad).setScale(ESCALA, RoundingMode.HALF_UP);
        insumo.setStockActual(nuevo);
        insumoRepository.save(insumo);
        registrarMovimiento(TipoMovimiento.ENTRADA, cantidad, motivo, insumo,
                idProveedor != null ? proveedorRepository.findById(idProveedor).orElse(null) : null,
                empleado);
    }

    @Transactional
    public void registrarMerma(Long idInsumo, BigDecimal cantidad, String motivo, Empleado empleado) {
        validarCantidad(cantidad);
        Insumo insumo = obtener(idInsumo);
        if (insumo.getStockActual().compareTo(cantidad) < 0) {
            throw new ReglaNegocioException("La merma supera el stock actual de " + insumo.getNombre());
        }
        insumo.setStockActual(insumo.getStockActual().subtract(cantidad).setScale(ESCALA, RoundingMode.HALF_UP));
        insumoRepository.save(insumo);
        registrarMovimiento(TipoMovimiento.MERMA, cantidad, motivo, insumo, null, empleado);
    }

    @Transactional
    public void registrarAjuste(Long idInsumo, BigDecimal stockObjetivo, String motivo, Empleado empleado) {
        if (stockObjetivo == null || stockObjetivo.compareTo(BigDecimal.ZERO) < 0) {
            throw new ReglaNegocioException("El stock objetivo no puede ser negativo");
        }
        Insumo insumo = obtener(idInsumo);
        BigDecimal diferencia = stockObjetivo.setScale(ESCALA, RoundingMode.HALF_UP)
                .subtract(insumo.getStockActual());
        if (diferencia.compareTo(BigDecimal.ZERO) == 0) {
            return;
        }
        insumo.setStockActual(stockObjetivo.setScale(ESCALA, RoundingMode.HALF_UP));
        insumoRepository.save(insumo);
        registrarMovimiento(TipoMovimiento.AJUSTE, diferencia.abs(), motivo, insumo, null, empleado);
    }

    /**
     * CU-04: descuenta insumos según la receta de cada producto vendido.
     * Nunca deja stock negativo: si falta, descuenta hasta 0 y reporta la
     * diferencia como advertencia para revisión del administrador.
     */
    @Transactional
    public List<String> descontarPorVenta(Pedido pedido, Empleado empleado) {
        Map<Long, BigDecimal> requeridoPorInsumo = new LinkedHashMap<>();

        for (DetallePedido detalle : pedido.getDetalles()) {
            List<ProductoInsumo> receta = productoInsumoRepository
                    .findByProductoIdProducto(detalle.getProducto().getIdProducto());
            for (ProductoInsumo componente : receta) {
                BigDecimal requerido = componente.getCantidadRequerida()
                        .multiply(BigDecimal.valueOf(detalle.getCantidad()))
                        .setScale(ESCALA, RoundingMode.HALF_UP);
                requeridoPorInsumo.merge(componente.getInsumo().getIdInsumo(), requerido, BigDecimal::add);
            }
        }

        List<String> advertencias = new ArrayList<>();
        for (Map.Entry<Long, BigDecimal> entry : requeridoPorInsumo.entrySet()) {
            Insumo insumo = obtener(entry.getKey());
            BigDecimal requerido = entry.getValue().setScale(ESCALA, RoundingMode.HALF_UP);
            BigDecimal disponible = insumo.getStockActual();

            if (disponible.compareTo(requerido) >= 0) {
                insumo.setStockActual(disponible.subtract(requerido).setScale(ESCALA, RoundingMode.HALF_UP));
                insumoRepository.save(insumo);
                registrarMovimiento(TipoMovimiento.SALIDA_VENTA, requerido,
                        "Venta pedido #" + pedido.getIdPedido(), insumo, null, empleado);
            } else {
                BigDecimal faltante = requerido.subtract(disponible).setScale(ESCALA, RoundingMode.HALF_UP);
                insumo.setStockActual(BigDecimal.ZERO.setScale(ESCALA));
                insumoRepository.save(insumo);
                if (disponible.compareTo(BigDecimal.ZERO) > 0) {
                    registrarMovimiento(TipoMovimiento.SALIDA_VENTA, disponible,
                            "Venta pedido #" + pedido.getIdPedido(), insumo, null, empleado);
                }
                advertencias.add(String.format(
                        "Stock insuficiente de '%s': faltaron %s %s. Stock dejado en 0 para revisión.",
                        insumo.getNombre(), faltante.stripTrailingZeros().toPlainString(),
                        insumo.getUnidadMedida()));
            }
        }
        return advertencias;
    }

    public List<ProductoInsumo> recetasDeProducto(Long idProducto) {
        return productoInsumoRepository.findByProductoIdProducto(idProducto);
    }

    @Transactional
    public void agregarReceta(Producto producto, Insumo insumo, BigDecimal cantidadRequerida) {
        validarCantidad(cantidadRequerida);
        if (productoInsumoRepository.existsByProductoIdProductoAndInsumoIdInsumo(
                producto.getIdProducto(), insumo.getIdInsumo())) {
            throw new ReglaNegocioException("Ese insumo ya está en la receta del producto");
        }
        ProductoInsumo receta = new ProductoInsumo();
        receta.setProducto(producto);
        receta.setInsumo(insumo);
        receta.setCantidadRequerida(cantidadRequerida.setScale(ESCALA, RoundingMode.HALF_UP));
        productoInsumoRepository.save(receta);
    }

    @Transactional
    public void eliminarReceta(Long idReceta) {
        productoInsumoRepository.deleteById(idReceta);
    }

    private void registrarMovimiento(TipoMovimiento tipo, BigDecimal cantidad, String motivo,
                                     Insumo insumo, Proveedor proveedor, Empleado empleado) {
        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setFechaHora(LocalDateTime.now());
        movimiento.setTipo(tipo);
        movimiento.setCantidad(cantidad.setScale(ESCALA, RoundingMode.HALF_UP));
        movimiento.setMotivo(motivo);
        movimiento.setInsumo(insumo);
        movimiento.setProveedor(proveedor);
        movimiento.setEmpleado(empleado);
        movimientoRepository.save(movimiento);
    }

    private void validarCantidad(BigDecimal cantidad) {
        if (cantidad == null || cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ReglaNegocioException("La cantidad debe ser mayor que cero");
        }
    }
}
