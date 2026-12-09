package com.juanvaldez.pos.service;

import com.juanvaldez.pos.exception.ReglaNegocioException;
import com.juanvaldez.pos.model.*;
import com.juanvaldez.pos.repository.AsignacionTurnoRepository;
import com.juanvaldez.pos.repository.EmpleadoRepository;
import com.juanvaldez.pos.repository.TurnoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TurnoServiceTest {

    @Mock private TurnoRepository turnoRepository;
    @Mock private AsignacionTurnoRepository asignacionRepository;
    @Mock private EmpleadoRepository empleadoRepository;

    private TurnoService turnoService;
    private Empleado empleado;
    private LocalDate fecha;

    @BeforeEach
    void setUp() {
        turnoService = new TurnoService(turnoRepository, asignacionRepository, empleadoRepository);
        empleado = new Empleado();
        empleado.setIdEmpleado(1L);
        empleado.setNombres("Ana");
        empleado.setApellidos("Pérez");
        fecha = LocalDate.of(2026, 12, 8);
    }

    @Test
    void rechazaTurnosSolapadosParaElMismoEmpleadoYFecha() {
        Turno existente = turno(1L, NombreTurno.APERTURA, "07:00", "13:00");
        Turno nuevo = turno(2L, NombreTurno.INTERMEDIO, "12:00", "17:00");

        when(empleadoRepository.findById(1L)).thenReturn(Optional.of(empleado));
        when(turnoRepository.findById(2L)).thenReturn(Optional.of(nuevo));
        when(asignacionRepository.findByEmpleadoIdEmpleadoAndFecha(1L, fecha))
                .thenReturn(List.of(asignacion(existente)));

        assertThrows(ReglaNegocioException.class,
                () -> turnoService.asignar(1L, 2L, fecha, PuestoAsignado.BARISTA));
        verify(asignacionRepository, never()).save(any());
    }

    @Test
    void permiteTurnosConsecutivosQueNoSeSolapan() {
        Turno existente = turno(1L, NombreTurno.APERTURA, "07:00", "13:00");
        Turno nuevo = turno(2L, NombreTurno.INTERMEDIO, "13:00", "17:00");

        when(empleadoRepository.findById(1L)).thenReturn(Optional.of(empleado));
        when(turnoRepository.findById(2L)).thenReturn(Optional.of(nuevo));
        when(asignacionRepository.findByEmpleadoIdEmpleadoAndFecha(1L, fecha))
                .thenReturn(List.of(asignacion(existente)));
        when(asignacionRepository.save(any(AsignacionTurno.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        AsignacionTurno creada = turnoService.asignar(1L, 2L, fecha, PuestoAsignado.CAJERO);

        assertEquals(fecha, creada.getFecha());
        assertEquals(PuestoAsignado.CAJERO, creada.getPuestoAsignado());
        assertEquals(EstadoAsignacion.PROGRAMADO, creada.getEstado());
        assertEquals(empleado, creada.getEmpleado());
    }

    @Test
    void permiteAsignarCuandoNoHayTurnosPrevios() {
        Turno nuevo = turno(1L, NombreTurno.APERTURA, "07:00", "13:00");

        when(empleadoRepository.findById(1L)).thenReturn(Optional.of(empleado));
        when(turnoRepository.findById(1L)).thenReturn(Optional.of(nuevo));
        when(asignacionRepository.findByEmpleadoIdEmpleadoAndFecha(1L, fecha))
                .thenReturn(List.of());
        when(asignacionRepository.save(any(AsignacionTurno.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        AsignacionTurno creada = turnoService.asignar(1L, 1L, fecha, PuestoAsignado.ADMINISTRADOR);

        assertEquals(PuestoAsignado.ADMINISTRADOR, creada.getPuestoAsignado());
    }

    @Test
    void exigeFechaYPuesto() {
        assertThrows(ReglaNegocioException.class,
                () -> turnoService.asignar(1L, 1L, null, PuestoAsignado.CAJERO));
        assertThrows(ReglaNegocioException.class,
                () -> turnoService.asignar(1L, 1L, fecha, null));
    }

    @Test
    void rechazaEmpleadoInexistente() {
        when(empleadoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ReglaNegocioException.class,
                () -> turnoService.asignar(99L, 1L, fecha, PuestoAsignado.CAJERO));
    }

    @Test
    void actualizaEstadoDeAsistencia() {
        AsignacionTurno asignacion = asignacion(turno(1L, NombreTurno.APERTURA, "07:00", "13:00"));
        asignacion.setIdAsignacion(5L);
        when(asignacionRepository.findById(5L)).thenReturn(Optional.of(asignacion));
        when(asignacionRepository.save(any(AsignacionTurno.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        turnoService.cambiarEstado(5L, EstadoAsignacion.CUMPLIDO);

        assertEquals(EstadoAsignacion.CUMPLIDO, asignacion.getEstado());
    }

    private Turno turno(Long id, NombreTurno nombre, String inicio, String fin) {
        Turno turno = new Turno();
        turno.setIdTurno(id);
        turno.setNombre(nombre);
        turno.setHoraInicio(LocalTime.parse(inicio));
        turno.setHoraFin(LocalTime.parse(fin));
        return turno;
    }

    private AsignacionTurno asignacion(Turno turno) {
        AsignacionTurno asignacion = new AsignacionTurno();
        asignacion.setEmpleado(empleado);
        asignacion.setTurno(turno);
        asignacion.setFecha(fecha);
        asignacion.setPuestoAsignado(PuestoAsignado.CAJERO);
        asignacion.setEstado(EstadoAsignacion.PROGRAMADO);
        return asignacion;
    }
}
