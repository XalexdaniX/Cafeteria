package com.juanvaldez.pos.repository;

import com.juanvaldez.pos.model.CajaDiaria;
import com.juanvaldez.pos.model.EstadoCaja;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CajaDiariaRepository extends JpaRepository<CajaDiaria, Long> {
    Optional<CajaDiaria> findFirstByEstadoOrderByFechaAperturaDesc(EstadoCaja estado);
    List<CajaDiaria> findAllByOrderByFechaAperturaDesc();

    /**
     * Bloqueo pesimista sobre la caja abierta: serializa los cobros para que
     * el correlativo del comprobante no se duplique bajo concurrencia.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CajaDiaria c where c.idCaja = :idCaja")
    Optional<CajaDiaria> findByIdForUpdate(@Param("idCaja") Long idCaja);
}
