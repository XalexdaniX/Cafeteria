package com.juanvaldez.pos.controller;

import com.juanvaldez.pos.exception.ReglaNegocioException;
import com.juanvaldez.pos.model.EstadoProducto;
import com.juanvaldez.pos.model.Producto;
import com.juanvaldez.pos.service.CatalogoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/catalogo")
public class CatalogoController {

    private final CatalogoService catalogoService;

    public CatalogoController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    @GetMapping
    public String index(Model model) {
        model.addAttribute("productos", catalogoService.listarProductos());
        model.addAttribute("categorias", catalogoService.listarCategorias());
        model.addAttribute("estados", EstadoProducto.values());
        return "catalogo/lista";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("producto", catalogoService.obtener(id));
            model.addAttribute("categorias", catalogoService.listarCategorias());
            model.addAttribute("estados", EstadoProducto.values());
            return "catalogo/form";
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/catalogo";
        }
    }

    @PostMapping
    public String guardar(@RequestParam(required = false) Long idProducto,
                          @RequestParam String nombre,
                          @RequestParam(required = false) String descripcion,
                          @RequestParam BigDecimal precio,
                          @RequestParam Long idCategoria,
                          @RequestParam(required = false) EstadoProducto estado,
                          RedirectAttributes redirect) {
        try {
            catalogoService.guardarProducto(idProducto, nombre, descripcion, precio, idCategoria, estado);
            redirect.addFlashAttribute("ok", "Producto guardado correctamente.");
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/catalogo";
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            catalogoService.cambiarEstado(id);
            redirect.addFlashAttribute("ok", "Estado del producto actualizado.");
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/catalogo";
    }

    @PostMapping("/categoria")
    public String crearCategoria(@RequestParam String nombre, RedirectAttributes redirect) {
        try {
            catalogoService.crearCategoria(nombre);
            redirect.addFlashAttribute("ok", "Categoría creada.");
        } catch (ReglaNegocioException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/catalogo";
    }
}
