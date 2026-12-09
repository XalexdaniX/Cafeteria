package com.juanvaldez.pos.service;

import com.juanvaldez.pos.model.AsignacionTurno;
import com.juanvaldez.pos.model.Empleado;
import com.juanvaldez.pos.model.EstadoEmpleado;
import com.juanvaldez.pos.model.PuestoAsignado;
import com.juanvaldez.pos.repository.AsignacionTurnoRepository;
import com.juanvaldez.pos.repository.EmpleadoRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class AuthService {

    private final EmpleadoRepository empleadoRepository;
    private final AsignacionTurnoRepository asignacionTurnoRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(EmpleadoRepository empleadoRepository,
                       AsignacionTurnoRepository asignacionTurnoRepository,
                       PasswordEncoder passwordEncoder) {
        this.empleadoRepository = empleadoRepository;
        this.asignacionTurnoRepository = asignacionTurnoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Optional<Empleado> autenticar(String usuario, String password) {
        if (usuario == null || password == null) {
            return Optional.empty();
        }
        return empleadoRepository.findByUsuario(usuario.trim())
                .filter(e -> e.getEstado() == EstadoEmpleado.ACTIVO)
                .filter(e -> passwordEncoder.matches(password, e.getPasswordHash()));
    }

    /**
     * El rol operativo se define por la asignación de turno del día actual
     * (personal multifuncional). Si no tiene turno programado hoy y su perfil
     * es administrativo, conserva el rol ADMINISTRADOR.
     */
    public PuestoAsignado resolverPuestoHoy(Empleado empleado) {
        List<AsignacionTurno> asignaciones = asignacionTurnoRepository
                .findByEmpleadoIdEmpleadoAndFecha(empleado.getIdEmpleado(), LocalDate.now());
        if (!asignaciones.isEmpty()) {
            return asignaciones.get(0).getPuestoAsignado();
        }
        if ("ADMINISTRADOR".equalsIgnoreCase(empleado.getCargoBase())) {
            return PuestoAsignado.ADMINISTRADOR;
        }
        return null;
    }

    public String hashPassword(String rawPassword) {
        return passwordEncoder.encode(rawPassword);
    }

    public Empleado obtener(Long idEmpleado) {
        return empleadoRepository.findById(idEmpleado)
                .orElseThrow(() -> new IllegalArgumentException("Empleado no encontrado"));
    }
}
