package com.juanvaldez.pos.service;

import com.juanvaldez.pos.exception.ReglaNegocioException;
import com.juanvaldez.pos.model.*;
import com.juanvaldez.pos.repository.AsignacionTurnoRepository;
import com.juanvaldez.pos.repository.EmpleadoRepository;
import com.juanvaldez.pos.repository.TurnoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class TurnoService {

    private final TurnoRepository turnoRepository;
    private final AsignacionTurnoRepository asignacionRepository;
    private final EmpleadoRepository empleadoRepository;

    public TurnoService(TurnoRepository turnoRepository,
                        AsignacionTurnoRepository asignacionRepository,
                        EmpleadoRepository empleadoRepository) {
        this.turnoRepository = turnoRepository;
        this.asignacionRepository = asignacionRepository;
        this.empleadoRepository = empleadoRepository;
    }

    public List<Turno> listarTurnos() {
        return turnoRepository.findAllByOrderByHoraInicioAsc();
    }

    public List<Empleado> empleadosActivos() {
        return empleadoRepository.findByEstadoOrderByApellidosAsc(EstadoEmpleado.ACTIVO);
    }

    public List<AsignacionTurno> asignacionesDelDia(LocalDate fecha) {
        return asignacionRepository.findByFechaOrderByTurnoHoraInicioAsc(fecha);
    }

    public List<AsignacionTurno> asignacionesSemana(LocalDate desde) {
        return asignacionRepository.findByFechaBetweenOrderByFechaAscTurnoHoraInicioAsc(
                desde, desde.plusDays(6));
    }

    /** CU-05: impide solapar dos turnos de un mismo empleado en la misma fecha. */
    @Transactional
    public AsignacionTurno asignar(Long idEmpleado, Long idTurno, LocalDate fecha,
                                   PuestoAsignado puesto) {
        if (fecha == null || puesto == null) {
            throw new ReglaNegocioException("Complete la fecha y el puesto asignado");
        }
        Empleado empleado = empleadoRepository.findById(idEmpleado)
                .orElseThrow(() -> new ReglaNegocioException("Empleado no encontrado"));
        Turno turno = turnoRepository.findById(idTurno)
                .orElseThrow(() -> new ReglaNegocioException("Turno no encontrado"));

        List<AsignacionTurno> existentes = asignacionRepository
                .findByEmpleadoIdEmpleadoAndFecha(idEmpleado, fecha);
        for (AsignacionTurno existente : existentes) {
            if (seSolapan(turno, existente.getTurno())) {
                throw new ReglaNegocioException(String.format(
                        "El empleado %s ya tiene el turno %s el %s y se solapa con el turno %s",
                        empleado.getNombreCompleto(), existente.getTurno().getNombre(), fecha,
                        turno.getNombre()));
            }
        }

        AsignacionTurno asignacion = new AsignacionTurno();
        asignacion.setEmpleado(empleado);
        asignacion.setTurno(turno);
        asignacion.setFecha(fecha);
        asignacion.setPuestoAsignado(puesto);
        asignacion.setEstado(EstadoAsignacion.PROGRAMADO);
        return asignacionRepository.save(asignacion);
    }

    @Transactional
    public void cambiarEstado(Long idAsignacion, EstadoAsignacion estado) {
        AsignacionTurno asignacion = asignacionRepository.findById(idAsignacion)
                .orElseThrow(() -> new ReglaNegocioException("Asignación no encontrada"));
        asignacion.setEstado(estado);
        asignacionRepository.save(asignacion);
    }

    private boolean seSolapan(Turno a, Turno b) {
        return a.getHoraInicio().isBefore(b.getHoraFin())
                && b.getHoraInicio().isBefore(a.getHoraFin());
    }
}
