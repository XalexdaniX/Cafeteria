package com.juanvaldez.pos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AccesoController {

    @GetMapping("/acceso-denegado")
    public String denegado() {
        return "error/acceso-denegado";
    }
}
