package com.juanvaldez.pos.repository;

import com.juanvaldez.pos.model.MedioPago;
import com.juanvaldez.pos.model.NombreMedioPago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MedioPagoRepository extends JpaRepository<MedioPago, Long> {
    Optional<MedioPago> findByNombre(NombreMedioPago nombre);
}
