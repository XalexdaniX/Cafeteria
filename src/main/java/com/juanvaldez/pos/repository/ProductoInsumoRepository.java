package com.juanvaldez.pos.repository;

import com.juanvaldez.pos.model.ProductoInsumo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductoInsumoRepository extends JpaRepository<ProductoInsumo, Long> {
    List<ProductoInsumo> findByProductoIdProducto(Long idProducto);
    List<ProductoInsumo> findByInsumoIdInsumo(Long idInsumo);
    boolean existsByProductoIdProductoAndInsumoIdInsumo(Long idProducto, Long idInsumo);
}
