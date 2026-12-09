package com.juanvaldez.pos.repository;

import com.juanvaldez.pos.model.Turno;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TurnoRepository extends JpaRepository<Turno, Long> {
    List<Turno> findAllByOrderByHoraInicioAsc();
}
