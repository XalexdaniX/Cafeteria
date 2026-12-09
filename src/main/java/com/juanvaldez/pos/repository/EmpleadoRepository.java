package com.juanvaldez.pos.repository;

import com.juanvaldez.pos.model.Empleado;
import com.juanvaldez.pos.model.EstadoEmpleado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmpleadoRepository extends JpaRepository<Empleado, Long> {
    Optional<Empleado> findByUsuario(String usuario);
    List<Empleado> findByEstadoOrderByApellidosAsc(EstadoEmpleado estado);
}
