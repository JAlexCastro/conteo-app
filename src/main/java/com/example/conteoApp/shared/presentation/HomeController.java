package com.example.conteoApp.shared.presentation;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/")
    public String inicio(Authentication authentication) {
        boolean contador = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_CONTADOR".equals(authority.getAuthority()));
        return contador ? "redirect:/inventarios/contar" : "redirect:/productos";
    }
}