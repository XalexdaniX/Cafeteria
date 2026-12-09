package com.juanvaldez.pos.repository;

import com.juanvaldez.pos.model.Insumo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InsumoRepository extends JpaRepository<Insumo, Long> {
    List<Insumo> findAllByOrderByNombreAsc();
}
