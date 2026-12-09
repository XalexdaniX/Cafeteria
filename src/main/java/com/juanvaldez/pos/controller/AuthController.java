package com.juanvaldez.pos.controller;

import com.juanvaldez.pos.model.Empleado;
import com.juanvaldez.pos.model.PuestoAsignado;
import com.juanvaldez.pos.service.AuthService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Optional;

@Controller
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/login")
    public String login(HttpSession session) {
        if (session.getAttribute("empleadoId") != null) {
            return "redirect:/inicio";
        }
        return "auth/login";
    }

    @PostMapping("/login")
    public String autenticar(@RequestParam String usuario,
                             @RequestParam String password,
                             HttpSession session,
                             Model model) {
        Optional<Empleado> empleado = authService.autenticar(usuario, password);
        if (empleado.isEmpty()) {
            model.addAttribute("error", "Usuario o contraseña incorrectos, o usuario inactivo.");
            model.addAttribute("usuario", usuario);
            return "auth/login";
        }
        Empleado e = empleado.get();
        PuestoAsignado puesto = authService.resolverPuestoHoy(e);

        session.setAttribute("empleadoId", e.getIdEmpleado());
        session.setAttribute("empleadoNombre", e.getNombreCompleto());
        session.setAttribute("puesto", puesto);

        return "redirect:/inicio";
    }

    @PostMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }
}
