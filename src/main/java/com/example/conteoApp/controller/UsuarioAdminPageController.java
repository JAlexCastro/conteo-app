package com.example.conteoApp.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class UsuarioAdminPageController {
    @GetMapping("/usuarios/administrar")
    public String administrarUsuarios() { return "usuarios"; }
}
