package com.juanvaldez.pos.controller;

import com.juanvaldez.pos.model.CajaDiaria;
import com.juanvaldez.pos.service.CajaService;
import com.juanvaldez.pos.service.InventarioService;
import com.juanvaldez.pos.service.PedidoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Optional;

@Controller
public class InicioController {

    private final CajaService cajaService;
    private final PedidoService pedidoService;
    private final InventarioService inventarioService;

    public InicioController(CajaService cajaService,
                            PedidoService pedidoService,
                            InventarioService inventarioService) {
        this.cajaService = cajaService;
        this.pedidoService = pedidoService;
        this.inventarioService = inventarioService;
    }

    @GetMapping("/")
    public String raiz() {
        return "redirect:/inicio";
    }

    @GetMapping("/inicio")
    public String inicio(Model model) {
        Optional<CajaDiaria> caja = cajaService.cajaAbierta();
        model.addAttribute("cajaAbierta", caja.orElse(null));
        model.addAttribute("resumen", caja.map(cajaService::resumen).orElse(null));
        model.addAttribute("colaBarra", pedidoService.listarColaBarra().size());
        model.addAttribute("alertas", inventarioService.listarAlertas());
        model.addAttribute("ultimosPedidos", pedidoService.listarTodos().stream().limit(5).toList());
        return "inicio";
    }
}
