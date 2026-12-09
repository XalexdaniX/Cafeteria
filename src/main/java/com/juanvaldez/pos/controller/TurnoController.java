package com.juanvaldez.pos.controller;

import com.juanvaldez.pos.exception.ReglaNegocioException;
import com.juanvaldez.pos.model.EstadoAsignacion;
import com.juanvaldez.pos.model.PuestoAsignado;
import com.juanvaldez.pos.service.TurnoService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/turnos")
public class TurnoController {

    private final TurnoService turnoService;

    public TurnoController(TurnoService turnoService) {
        this.turnoService = turnoService;
    }

    @GetMapping
    public String index(@RequestParam(required = false)
                        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                        Model model) {
        LocalDate dia = fecha != null ? fecha : LocalDate.now();
        model.addAttribute("fecha", dia);
        model.addAttribute("asignaciones", turnoService.asignacionesDelDia(dia));
        model.addAttribute("semana", turnoService.asignacionesSemana(dia));
        model.addAttribute("turnos", turnoService.listarTurnos());
        model.addAttribute("empleados", turnoService.empleadosActivos());
        model.addAttribute("puestos", PuestoAsignado.values());
        model.addAttribute("estados", EstadoAsignacion.values());
        return "turnos/lista";
    }

    @PostMapping("/asignar")
    public String asignar(@RequestParam Long empleadoId,
                          @RequestParam Long turnoId,
                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                          @RequestParam PuestoAsignado puestoAsignado,
                          RedirectAttributes redirect) {
        try {
            turnoService.asignar(empleadoId, turnoId, fecha, puestoAsignado);
            redirect.addFlashAttribute("ok", "Turno asignado correctamente.");
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/turnos?fecha=" + fecha;
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id,
                                @RequestParam EstadoAsignacion estado,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                                RedirectAttributes redirect) {
        try {
            turnoService.cambiarEstado(id, estado);
            redirect.addFlashAttribute("ok", "Asistencia actualizada.");
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/turnos?fecha=" + fecha;
    }
}
