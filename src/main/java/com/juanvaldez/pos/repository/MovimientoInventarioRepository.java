package com.juanvaldez.pos.repository;

import com.juanvaldez.pos.model.MovimientoInventario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Long> {
    List<MovimientoInventario> findByInsumoIdInsumoOrderByFechaHoraDesc(Long idInsumo);
    List<MovimientoInventario> findTop100ByOrderByFechaHoraDesc();
}
