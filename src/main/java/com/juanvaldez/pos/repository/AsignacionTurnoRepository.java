package com.juanvaldez.pos.repository;

import com.juanvaldez.pos.model.AsignacionTurno;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AsignacionTurnoRepository extends JpaRepository<AsignacionTurno, Long> {
    List<AsignacionTurno> findByFechaOrderByTurnoHoraInicioAsc(LocalDate fecha);
    List<AsignacionTurno> findByEmpleadoIdEmpleadoAndFecha(Long idEmpleado, LocalDate fecha);
    List<AsignacionTurno> findByFechaBetweenOrderByFechaAscTurnoHoraInicioAsc(LocalDate desde, LocalDate hasta);
}
