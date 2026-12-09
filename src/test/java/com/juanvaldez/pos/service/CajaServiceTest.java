package com.juanvaldez.pos.service;

import com.juanvaldez.pos.dto.ResumenCaja;
import com.juanvaldez.pos.exception.ReglaNegocioException;
import com.juanvaldez.pos.model.*;
import com.juanvaldez.pos.repository.CajaDiariaRepository;
import com.juanvaldez.pos.repository.CobroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CajaServiceTest {

    @Mock
    private CajaDiariaRepository cajaRepository;

    @Mock
    private CobroRepository cobroRepository;

    private CajaService cajaService;

    @BeforeEach
    void setUp() {
        cajaService = new CajaService(cajaRepository, cobroRepository);
    }

    @Test
    void agrupaCobrosPorMedioDePagoYCalculaEfectivoEsperado() {
        CajaDiaria caja = cajaAbierta("50.00");
        when(cobroRepository.findByCajaIdCajaAndEstado(1L, EstadoCobro.APROBADO))
                .thenReturn(List.of(cobro("100.00", NombreMedioPago.EFECTIVO),
                        cobro("50.00", NombreMedioPago.TARJETA_IZIPAY)));

        ResumenCaja resumen = cajaService.resumen(caja);

        assertEquals(new BigDecimal("50.00"), resumen.getMontoInicial());
        assertEquals(new BigDecimal("100.00"), resumen.getEfectivoTotal());
        assertEquals(new BigDecimal("50.00"), resumen.getTarjetaTotal());
        assertEquals(new BigDecimal("150.00"), resumen.getTotalCobros());
        assertEquals(new BigDecimal("150.00"), resumen.getEfectivoEsperado());
        assertEquals(2, resumen.getCantidadCobros());
    }

    @Test
    void cierreCalculaDiferenciaNegativa() {
        CajaDiaria caja = cajaAbierta("50.00");
        when(cajaRepository.findFirstByEstadoOrderByFechaAperturaDesc(EstadoCaja.ABIERTA))
                .thenReturn(Optional.of(caja));
        when(cobroRepository.findByCajaIdCajaAndEstado(1L, EstadoCobro.APROBADO))
                .thenReturn(List.of(cobro("100.00", NombreMedioPago.EFECTIVO)));
        when(cajaRepository.save(any(CajaDiaria.class))).thenAnswer(inv -> inv.getArgument(0));

        CajaDiaria cerrada = cajaService.cerrarCaja(new BigDecimal("140.00"));

        assertEquals(new BigDecimal("-10.00"), cerrada.getDiferencia());
        assertEquals(new BigDecimal("140.00"), cerrada.getMontoContado());
        assertEquals(EstadoCaja.CERRADA, cerrada.getEstado());
        assertNotNull(cerrada.getFechaCierre());
        verify(cajaRepository).save(caja);
    }

    @Test
    void cierreConCuadreExactoDaDiferenciaCero() {
        CajaDiaria caja = cajaAbierta("50.00");
        when(cajaRepository.findFirstByEstadoOrderByFechaAperturaDesc(EstadoCaja.ABIERTA))
                .thenReturn(Optional.of(caja));
        when(cobroRepository.findByCajaIdCajaAndEstado(1L, EstadoCobro.APROBADO))
                .thenReturn(List.of(cobro("100.00", NombreMedioPago.EFECTIVO)));
        when(cajaRepository.save(any(CajaDiaria.class))).thenAnswer(inv -> inv.getArgument(0));

        CajaDiaria cerrada = cajaService.cerrarCaja(new BigDecimal("150.00"));

        assertEquals(0, cerrada.getDiferencia().compareTo(BigDecimal.ZERO));
    }

    @Test
    void noPermiteAbrirDosCajas() {
        when(cajaRepository.findFirstByEstadoOrderByFechaAperturaDesc(EstadoCaja.ABIERTA))
                .thenReturn(Optional.of(cajaAbierta("50.00")));

        assertThrows(ReglaNegocioException.class,
                () -> cajaService.abrirCaja(new BigDecimal("50.00"), empleado()));
    }

    @Test
    void abreCajaCuandoNoHayNingunaAbierta() {
        when(cajaRepository.findFirstByEstadoOrderByFechaAperturaDesc(EstadoCaja.ABIERTA))
                .thenReturn(Optional.empty());
        when(cajaRepository.save(any(CajaDiaria.class))).thenAnswer(inv -> inv.getArgument(0));

        CajaDiaria caja = cajaService.abrirCaja(new BigDecimal("80.00"), empleado());

        assertEquals(EstadoCaja.ABIERTA, caja.getEstado());
        assertEquals(new BigDecimal("80.00"), caja.getMontoInicial());
        assertNotNull(caja.getFechaApertura());
    }

    @Test
    void rechazaMontoInicialNegativo() {
        assertThrows(ReglaNegocioException.class,
                () -> cajaService.abrirCaja(new BigDecimal("-1"), empleado()));
    }

    @Test
    void cerrarSinCajaAbiertaFalla() {
        when(cajaRepository.findFirstByEstadoOrderByFechaAperturaDesc(EstadoCaja.ABIERTA))
                .thenReturn(Optional.empty());

        assertThrows(ReglaNegocioException.class,
                () -> cajaService.cerrarCaja(new BigDecimal("100.00")));
    }

    private CajaDiaria cajaAbierta(String inicial) {
        CajaDiaria caja = new CajaDiaria();
        caja.setIdCaja(1L);
        caja.setFechaApertura(LocalDateTime.now());
        caja.setMontoInicial(new BigDecimal(inicial));
        caja.setEstado(EstadoCaja.ABIERTA);
        caja.setEmpleadoResponsable(empleado());
        return caja;
    }

    private Cobro cobro(String monto, NombreMedioPago nombreMedio) {
        MedioPago medio = new MedioPago();
        medio.setNombre(nombreMedio);
        Cobro cobro = new Cobro();
        cobro.setMonto(new BigDecimal(monto));
        cobro.setEstado(EstadoCobro.APROBADO);
        cobro.setMedioPago(medio);
        return cobro;
    }

    private Empleado empleado() {
        Empleado empleado = new Empleado();
        empleado.setIdEmpleado(1L);
        empleado.setNombres("Cajero");
        empleado.setApellidos("Prueba");
        return empleado;
    }
}
