package com.juanvaldez.pos.service;

import com.juanvaldez.pos.dto.ResumenCaja;
import com.juanvaldez.pos.exception.ReglaNegocioException;
import com.juanvaldez.pos.model.*;
import com.juanvaldez.pos.repository.CajaDiariaRepository;
import com.juanvaldez.pos.repository.CobroRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class CajaService {

    private final CajaDiariaRepository cajaRepository;
    private final CobroRepository cobroRepository;

    public CajaService(CajaDiariaRepository cajaRepository,
                       CobroRepository cobroRepository) {
        this.cajaRepository = cajaRepository;
        this.cobroRepository = cobroRepository;
    }

    public Optional<CajaDiaria> cajaAbierta() {
        return cajaRepository.findFirstByEstadoOrderByFechaAperturaDesc(EstadoCaja.ABIERTA);
    }

    public CajaDiaria obtenerCajaAbierta() {
        return cajaAbierta()
                .orElseThrow(() -> new ReglaNegocioException("No hay una caja abierta. Realice la apertura de caja."));
    }

    /**
     * Variante para el cobro: bloquea la fila de la caja abierta hasta que
     * termine la transacción, garantizando un correlativo de comprobante único.
     */
    @Transactional
    public CajaDiaria obtenerCajaAbiertaParaCobro() {
        CajaDiaria abierta = obtenerCajaAbierta();
        return cajaRepository.findByIdForUpdate(abierta.getIdCaja())
                .orElseThrow(() -> new ReglaNegocioException(
                        "No hay una caja abierta. Realice la apertura de caja."));
    }

    public List<CajaDiaria> historial() {
        return cajaRepository.findAllByOrderByFechaAperturaDesc();
    }

    @Transactional
    public CajaDiaria abrirCaja(BigDecimal montoInicial, Empleado responsable) {
        if (montoInicial == null || montoInicial.compareTo(BigDecimal.ZERO) < 0) {
            throw new ReglaNegocioException("El monto inicial no puede ser negativo");
        }
        if (cajaAbierta().isPresent()) {
            throw new ReglaNegocioException("Ya existe una caja abierta. Debe cerrarla antes de abrir otra.");
        }
        CajaDiaria caja = new CajaDiaria();
        caja.setFechaApertura(LocalDateTime.now());
        caja.setMontoInicial(montoInicial);
        caja.setEstado(EstadoCaja.ABIERTA);
        caja.setEmpleadoResponsable(responsable);
        return cajaRepository.save(caja);
    }

    /** CU-03: resumen agrupado por medio de pago de los cobros aprobados. */
    public ResumenCaja resumen(CajaDiaria caja) {
        List<Cobro> cobros = cobroRepository.findByCajaIdCajaAndEstado(caja.getIdCaja(), EstadoCobro.APROBADO);

        BigDecimal efectivo = BigDecimal.ZERO;
        BigDecimal tarjeta = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;

        for (Cobro cobro : cobros) {
            BigDecimal monto = cobro.getMonto();
            if (cobro.getMedioPago().getNombre() == NombreMedioPago.EFECTIVO) {
                efectivo = efectivo.add(monto);
            } else {
                tarjeta = tarjeta.add(monto);
            }
            total = total.add(monto);
        }

        BigDecimal inicial = caja.getMontoInicial() != null ? caja.getMontoInicial() : BigDecimal.ZERO;
        BigDecimal esperado = inicial.add(efectivo);

        return new ResumenCaja(inicial, efectivo, tarjeta, total, esperado, cobros.size());
    }

    public ResumenCaja resumenActual() {
        return resumen(obtenerCajaAbierta());
    }

    public List<Cobro> cobrosDeCaja(CajaDiaria caja) {
        return cobroRepository.findByCajaIdCajaOrderByFechaHoraDesc(caja.getIdCaja());
    }

    @Transactional
    public CajaDiaria cerrarCaja(BigDecimal montoContado) {
        CajaDiaria caja = obtenerCajaAbierta();
        if (montoContado == null || montoContado.compareTo(BigDecimal.ZERO) < 0) {
            throw new ReglaNegocioException("El monto contado no puede ser negativo");
        }
        ResumenCaja resumen = resumen(caja);
        BigDecimal diferencia = montoContado.subtract(resumen.getEfectivoEsperado());

        caja.setMontoContado(montoContado);
        caja.setDiferencia(diferencia);
        caja.setFechaCierre(LocalDateTime.now());
        caja.setEstado(EstadoCaja.CERRADA);
        return cajaRepository.save(caja);
    }
}
