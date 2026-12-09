package com.juanvaldez.pos.repository;

import com.juanvaldez.pos.model.ComprobanteVenta;
import com.juanvaldez.pos.model.TipoComprobante;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ComprobanteVentaRepository extends JpaRepository<ComprobanteVenta, Long> {
    Optional<ComprobanteVenta> findByCobroIdCobro(Long idCobro);
    Optional<ComprobanteVenta> findTopBySerieAndTipoOrderByNumeroDesc(String serie, TipoComprobante tipo);
}
