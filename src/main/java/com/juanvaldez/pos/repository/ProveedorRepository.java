package com.juanvaldez.pos.repository;

import com.juanvaldez.pos.model.Proveedor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProveedorRepository extends JpaRepository<Proveedor, Long> {
    List<Proveedor> findAllByOrderByRazonSocialAsc();
}
