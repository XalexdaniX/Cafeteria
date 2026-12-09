package com.juanvaldez.pos.controller;

import com.juanvaldez.pos.config.SessionService;
import com.juanvaldez.pos.exception.ReglaNegocioException;
import com.juanvaldez.pos.model.Empleado;
import com.juanvaldez.pos.model.EstadoPedido;
import com.juanvaldez.pos.model.Pedido;
import com.juanvaldez.pos.model.TipoConsumo;
import com.juanvaldez.pos.service.PedidoService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/pedidos")
public class PedidoController {

    private final PedidoService pedidoService;
    private final SessionService sessionService;

    public PedidoController(PedidoService pedidoService, SessionService sessionService) {
        this.pedidoService = pedidoService;
        this.sessionService = sessionService;
    }

    @GetMapping
    public String catalogo(Model model) {
        model.addAttribute("productos", pedidoService.productosActivos());
        model.addAttribute("tiposConsumo", TipoConsumo.values());
        return "pedidos/catalogo";
    }

    @PostMapping
    public String registrar(@RequestParam TipoConsumo tipoConsumo,
                            @RequestParam(required = false) List<Long> productoId,
                            @RequestParam(required = false) List<String> cantidad,
                            @RequestParam(required = false) List<String> observacion,
                            HttpSession session,
                            RedirectAttributes redirect) {
        try {
            Empleado empleado = sessionService.actual(session);
            List<Integer> cantidades = new java.util.ArrayList<>();
            if (cantidad != null) {
                for (String raw : cantidad) {
                    try {
                        cantidades.add(raw == null || raw.isBlank() ? 0 : Integer.parseInt(raw.trim()));
                    } catch (NumberFormatException ex) {
                        cantidades.add(0);
                    }
                }
            }
            Pedido pedido = pedidoService.registrarPedido(empleado, tipoConsumo,
                    productoId, cantidades, observacion);
            redirect.addFlashAttribute("ok", "Pedido #" + pedido.getIdPedido() + " registrado.");
            return "redirect:/pedidos/" + pedido.getIdPedido();
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/pedidos";
        }
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("pedido", pedidoService.obtener(id));
            return "pedidos/detalle";
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/pedidos";
        }
    }

    @GetMapping("/barra")
    public String barra(Model model) {
        model.addAttribute("pedidos", pedidoService.listarColaBarra());
        return "pedidos/barra";
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id,
                                @RequestParam EstadoPedido estado,
                                HttpSession session,
                                RedirectAttributes redirect) {
        try {
            Empleado empleado = sessionService.actual(session);
            pedidoService.cambiarEstado(id, estado, empleado);
            redirect.addFlashAttribute("ok", "Estado actualizado a " + estado);
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/pedidos/barra";
    }

    @PostMapping("/{id}/cancelar")
    public String cancelar(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            pedidoService.cancelar(id);
            redirect.addFlashAttribute("ok", "Pedido cancelado.");
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/pedidos/" + id;
    }

    @GetMapping("/lista")
    public String lista(Model model) {
        model.addAttribute("pedidos", pedidoService.listarTodos());
        return "pedidos/lista";
    }
}
