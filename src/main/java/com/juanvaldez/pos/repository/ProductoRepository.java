package com.juanvaldez.pos.repository;

import com.juanvaldez.pos.model.EstadoProducto;
import com.juanvaldez.pos.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductoRepository extends JpaRepository<Producto, Long> {
    List<Producto> findByEstadoOrderByNombreAsc(EstadoProducto estado);
    List<Producto> findAllByOrderByNombreAsc();
    long countByCategoriaIdCategoria(Long idCategoria);
}
