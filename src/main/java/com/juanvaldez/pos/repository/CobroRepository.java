package com.juanvaldez.pos.repository;

import com.juanvaldez.pos.model.Cobro;
import com.juanvaldez.pos.model.EstadoCobro;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CobroRepository extends JpaRepository<Cobro, Long> {
    List<Cobro> findByCajaIdCajaAndEstado(Long idCaja, EstadoCobro estado);
    List<Cobro> findByCajaIdCajaOrderByFechaHoraDesc(Long idCaja);
    boolean existsByPedidoIdPedido(Long idPedido);
}
