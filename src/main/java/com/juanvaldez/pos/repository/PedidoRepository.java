package com.juanvaldez.pos.repository;

import com.juanvaldez.pos.model.EstadoPedido;
import com.juanvaldez.pos.model.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    List<Pedido> findByEstadoInOrderByFechaHoraAsc(Collection<EstadoPedido> estados);
    List<Pedido> findAllByOrderByFechaHoraDesc();

    @Query("select coalesce(max(p.idPedido), 0) from Pedido p")
    long maxId();
}
