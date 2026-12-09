package com.juanvaldez.pos.config;

import com.juanvaldez.pos.model.Insumo;
import com.juanvaldez.pos.model.PuestoAsignado;
import com.juanvaldez.pos.service.InventarioService;
import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

/**
 * Inyecta en todas las vistas el usuario de sesión y el conteo de alertas
 * de stock (badge persistente para Administrador y Barista).
 */
@ControllerAdvice
public class GlobalModelAdvice {

    private final InventarioService inventarioService;

    public GlobalModelAdvice(InventarioService inventarioService) {
        this.inventarioService = inventarioService;
    }

    @ModelAttribute
    public void datosComunes(Model model, HttpSession session) {
        Object empleadoId = session.getAttribute("empleadoId");
        PuestoAsignado puesto = (PuestoAsignado) session.getAttribute("puesto");

        model.addAttribute("usuarioActual", session.getAttribute("empleadoNombre"));
        model.addAttribute("puestoActual", puesto);
        model.addAttribute("esAdmin", puesto == PuestoAsignado.ADMINISTRADOR);
        model.addAttribute("esCajero", puesto == PuestoAsignado.CAJERO);
        model.addAttribute("esBarista", puesto == PuestoAsignado.BARISTA);

        List<Insumo> alertas = empleadoId != null ? inventarioService.listarAlertas() : List.of();
        model.addAttribute("alertasStock", alertas);
        model.addAttribute("cantidadAlertas", alertas.size());
    }
}
