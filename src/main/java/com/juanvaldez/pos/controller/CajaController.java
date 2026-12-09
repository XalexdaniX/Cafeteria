package com.juanvaldez.pos.controller;

import com.juanvaldez.pos.config.SessionService;
import com.juanvaldez.pos.exception.ReglaNegocioException;
import com.juanvaldez.pos.model.CajaDiaria;
import com.juanvaldez.pos.model.Empleado;
import com.juanvaldez.pos.service.CajaService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.Optional;

@Controller
@RequestMapping("/caja")
public class CajaController {

    private final CajaService cajaService;
    private final SessionService sessionService;

    public CajaController(CajaService cajaService, SessionService sessionService) {
        this.cajaService = cajaService;
        this.sessionService = sessionService;
    }

    @GetMapping
    public String index(Model model) {
        Optional<CajaDiaria> caja = cajaService.cajaAbierta();
        model.addAttribute("caja", caja.orElse(null));
        model.addAttribute("resumen", caja.map(cajaService::resumen).orElse(null));
        model.addAttribute("cobros", caja.map(cajaService::cobrosDeCaja).orElse(java.util.List.of()));
        model.addAttribute("historial", cajaService.historial());
        return "caja/index";
    }

    @PostMapping("/apertura")
    public String apertura(@RequestParam BigDecimal montoInicial,
                           HttpSession session,
                           RedirectAttributes redirect) {
        try {
            Empleado empleado = sessionService.actual(session);
            cajaService.abrirCaja(montoInicial, empleado);
            redirect.addFlashAttribute("ok", "Caja abierta correctamente.");
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/caja";
    }

    @PostMapping("/cierre")
    public String cierre(@RequestParam BigDecimal montoContado, RedirectAttributes redirect) {
        try {
            CajaDiaria caja = cajaService.cerrarCaja(montoContado);
            redirect.addFlashAttribute("ok", "Caja cerrada. Diferencia: S/ "
                    + caja.getDiferencia().toPlainString());
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/caja";
    }
}
