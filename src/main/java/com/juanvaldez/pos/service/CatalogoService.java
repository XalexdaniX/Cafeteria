package com.juanvaldez.pos.service;

import com.juanvaldez.pos.exception.ReglaNegocioException;
import com.juanvaldez.pos.model.Categoria;
import com.juanvaldez.pos.model.EstadoProducto;
import com.juanvaldez.pos.model.Producto;
import com.juanvaldez.pos.repository.CategoriaRepository;
import com.juanvaldez.pos.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CatalogoService {

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;

    public CatalogoService(ProductoRepository productoRepository,
                           CategoriaRepository categoriaRepository) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
    }

    public List<Producto> listarProductos() {
        return productoRepository.findAllByOrderByNombreAsc();
    }

    public List<Producto> listarActivos() {
        return productoRepository.findByEstadoOrderByNombreAsc(EstadoProducto.ACTIVO);
    }

    public List<Categoria> listarCategorias() {
        return categoriaRepository.findAll();
    }

    public Producto obtener(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new ReglaNegocioException("Producto no encontrado"));
    }

    @Transactional
    public Producto guardarProducto(Long idProducto, String nombre, String descripcion,
                                    BigDecimal precio, Long idCategoria, EstadoProducto estado) {
        if (nombre == null || nombre.isBlank()) {
            throw new ReglaNegocioException("El nombre del producto es obligatorio");
        }
        if (precio == null || precio.compareTo(BigDecimal.ZERO) < 0) {
            throw new ReglaNegocioException("El precio debe ser mayor o igual a cero");
        }
        Categoria categoria = categoriaRepository.findById(idCategoria)
                .orElseThrow(() -> new ReglaNegocioException("Categoría no encontrada"));

        Producto producto = idProducto != null
                ? obtener(idProducto)
                : new Producto();
        producto.setNombre(nombre.trim());
        producto.setDescripcion(descripcion == null || descripcion.isBlank() ? null : descripcion.trim());
        producto.setPrecio(precio);
        producto.setCategoria(categoria);
        producto.setEstado(estado != null ? estado : EstadoProducto.ACTIVO);
        return productoRepository.save(producto);
    }

    @Transactional
    public void cambiarEstado(Long idProducto) {
        Producto producto = obtener(idProducto);
        producto.setEstado(producto.getEstado() == EstadoProducto.ACTIVO
                ? EstadoProducto.INACTIVO
                : EstadoProducto.ACTIVO);
        productoRepository.save(producto);
    }

    @Transactional
    public Categoria crearCategoria(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new ReglaNegocioException("El nombre de la categoría es obligatorio");
        }
        categoriaRepository.findByNombre(nombre.trim()).ifPresent(c -> {
            throw new ReglaNegocioException("La categoría ya existe");
        });
        return categoriaRepository.save(new Categoria(nombre.trim()));
    }
}
