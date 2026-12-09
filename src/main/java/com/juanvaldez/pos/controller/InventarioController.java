package com.juanvaldez.pos.controller;

import com.juanvaldez.pos.config.SessionService;
import com.juanvaldez.pos.exception.ReglaNegocioException;
import com.juanvaldez.pos.model.Empleado;
import com.juanvaldez.pos.model.Insumo;
import com.juanvaldez.pos.model.Producto;
import com.juanvaldez.pos.model.UnidadMedida;
import com.juanvaldez.pos.service.CatalogoService;
import com.juanvaldez.pos.service.InventarioService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/inventario")
public class InventarioController {

    private final InventarioService inventarioService;
    private final CatalogoService catalogoService;
    private final SessionService sessionService;

    public InventarioController(InventarioService inventarioService,
                                CatalogoService catalogoService,
                                SessionService sessionService) {
        this.inventarioService = inventarioService;
        this.catalogoService = catalogoService;
        this.sessionService = sessionService;
    }

    @GetMapping
    public String index(Model model) {
        model.addAttribute("insumos", inventarioService.listarInsumos());
        model.addAttribute("alertas", inventarioService.listarAlertas());
        model.addAttribute("proveedores", inventarioService.listarProveedores());
        model.addAttribute("movimientos", inventarioService.ultimosMovimientos());
        model.addAttribute("unidades", UnidadMedida.values());
        return "inventario/lista";
    }

    @GetMapping("/insumos/{id}")
    public String kardex(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        try {
            Insumo insumo = inventarioService.obtener(id);
            model.addAttribute("insumo", insumo);
            model.addAttribute("movimientos", inventarioService.kardex(id));
            return "inventario/kardex";
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/inventario";
        }
    }

    @PostMapping("/entrada")
    public String entrada(@RequestParam Long insumoId,
                          @RequestParam BigDecimal cantidad,
                          @RequestParam(required = false) Long proveedorId,
                          @RequestParam(required = false) String motivo,
                          HttpSession session,
                          RedirectAttributes redirect) {
        try {
            Empleado empleado = sessionService.actual(session);
            inventarioService.registrarEntrada(insumoId, cantidad, proveedorId, motivo, empleado);
            redirect.addFlashAttribute("ok", "Entrada registrada.");
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/inventario";
    }

    @PostMapping("/merma")
    public String merma(@RequestParam Long insumoId,
                        @RequestParam BigDecimal cantidad,
                        @RequestParam(required = false) String motivo,
                        HttpSession session,
                        RedirectAttributes redirect) {
        try {
            Empleado empleado = sessionService.actual(session);
            inventarioService.registrarMerma(insumoId, cantidad, motivo, empleado);
            redirect.addFlashAttribute("ok", "Merma registrada.");
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/inventario";
    }

    @PostMapping("/ajuste")
    public String ajuste(@RequestParam Long insumoId,
                         @RequestParam BigDecimal stockObjetivo,
                         @RequestParam(required = false) String motivo,
                         HttpSession session,
                         RedirectAttributes redirect) {
        try {
            Empleado empleado = sessionService.actual(session);
            inventarioService.registrarAjuste(insumoId, stockObjetivo, motivo, empleado);
            redirect.addFlashAttribute("ok", "Ajuste registrado.");
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/inventario";
    }

    @PostMapping("/proveedor")
    public String proveedor(@RequestParam String razonSocial,
                            @RequestParam String ruc,
                            @RequestParam(required = false) String contacto,
                            RedirectAttributes redirect) {
        try {
            inventarioService.crearProveedor(razonSocial, ruc, contacto);
            redirect.addFlashAttribute("ok", "Proveedor registrado.");
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/inventario";
    }

    @GetMapping("/recetas")
    public String recetas(Model model) {
        model.addAttribute("productos", catalogoService.listarProductos());
        return "inventario/recetas";
    }

    @GetMapping("/recetas/{productoId}")
    public String recetaDetalle(@PathVariable Long productoId, Model model, RedirectAttributes redirect) {
        try {
            Producto producto = catalogoService.obtener(productoId);
            model.addAttribute("producto", producto);
            model.addAttribute("recetas", inventarioService.recetasDeProducto(productoId));
            model.addAttribute("insumos", inventarioService.listarInsumos());
            return "inventario/receta_detalle";
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/inventario/recetas";
        }
    }

    @PostMapping("/recetas")
    public String agregarReceta(@RequestParam Long productoId,
                                @RequestParam Long insumoId,
                                @RequestParam BigDecimal cantidadRequerida,
                                RedirectAttributes redirect) {
        try {
            Producto producto = catalogoService.obtener(productoId);
            Insumo insumo = inventarioService.obtener(insumoId);
            inventarioService.agregarReceta(producto, insumo, cantidadRequerida);
            redirect.addFlashAttribute("ok", "Insumo agregado a la receta.");
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/inventario/recetas/" + productoId;
    }

    @PostMapping("/recetas/{idReceta}/eliminar")
    public String eliminarReceta(@PathVariable Long idReceta,
                                 @RequestParam Long productoId,
                                 RedirectAttributes redirect) {
        try {
            inventarioService.eliminarReceta(idReceta);
            redirect.addFlashAttribute("ok", "Insumo eliminado de la receta.");
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/inventario/recetas/" + productoId;
    }
}
