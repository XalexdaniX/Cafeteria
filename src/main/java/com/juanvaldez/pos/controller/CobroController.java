package com.juanvaldez.pos.controller;

import com.juanvaldez.pos.config.SessionService;
import com.juanvaldez.pos.exception.ReglaNegocioException;
import com.juanvaldez.pos.model.*;
import com.juanvaldez.pos.service.CajaService;
import com.juanvaldez.pos.service.CobroService;
import com.juanvaldez.pos.service.PedidoService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/cobros")
public class CobroController {

    private final CobroService cobroService;
    private final PedidoService pedidoService;
    private final CajaService cajaService;
    private final SessionService sessionService;

    public CobroController(CobroService cobroService, PedidoService pedidoService,
                           CajaService cajaService, SessionService sessionService) {
        this.cobroService = cobroService;
        this.pedidoService = pedidoService;
        this.cajaService = cajaService;
        this.sessionService = sessionService;
    }

    @GetMapping("/{pedidoId}")
    public String formulario(@PathVariable Long pedidoId, Model model, RedirectAttributes redirect) {
        try {
            cajaService.obtenerCajaAbierta();
            Pedido pedido = pedidoService.obtener(pedidoId);
            if (pedido.getEstado() == EstadoPedido.PAGADO) {
                redirect.addFlashAttribute("error", "El pedido ya está pagado.");
                return "redirect:/pedidos/" + pedidoId;
            }
            model.addAttribute("pedido", pedido);
            model.addAttribute("mediosPago", cobroService.listarMediosPago());
            model.addAttribute("tiposComprobante", TipoComprobante.values());
            return "cobros/cobro";
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/caja";
        }
    }

    @PostMapping("/{pedidoId}")
    public String cobrar(@PathVariable Long pedidoId,
                         @RequestParam Long medioPagoId,
                         @RequestParam(required = false) String montoRecibido,
                         @RequestParam(required = false) String referenciaOperacion,
                         @RequestParam TipoComprobante tipoComprobante,
                         @RequestParam(required = false) String documentoCliente,
                         @RequestParam(required = false) String nombreCliente,
                         HttpSession session,
                         RedirectAttributes redirect) {
        try {
            BigDecimal monto = (montoRecibido == null || montoRecibido.isBlank())
                    ? null : new BigDecimal(montoRecibido.trim());
            Empleado empleado = sessionService.actual(session);
            var resultado = cobroService.cobrar(pedidoId, medioPagoId, monto,
                    referenciaOperacion, tipoComprobante, documentoCliente, nombreCliente, empleado);
            redirect.addFlashAttribute("ok", "Cobro registrado correctamente.");
            if (!resultado.getAdvertenciasStock().isEmpty()) {
                redirect.addFlashAttribute("advertencias", resultado.getAdvertenciasStock());
            }
            return "redirect:/cobros/comprobante/" + resultado.getCobro().getIdCobro();
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/cobros/" + pedidoId;
        }
    }

    @GetMapping("/comprobante/{idCobro}")
    public String comprobante(@PathVariable Long idCobro, Model model, RedirectAttributes redirect) {
        try {
            Cobro cobro = cobroService.obtenerCobro(idCobro);
            ComprobanteVenta comprobante = cobroService.comprobanteDeCobro(idCobro);
            model.addAttribute("cobro", cobro);
            model.addAttribute("comprobante", comprobante);
            model.addAttribute("pedido", cobro.getPedido());
            return "cobros/comprobante";
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/inicio";
        }
    }
}
