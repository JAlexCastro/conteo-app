package com.example.conteoApp.controller;

import com.example.conteoApp.model.Formato;
import com.example.conteoApp.model.Producto;
import com.example.conteoApp.service.ProductoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/productos")
public class ProductoController {

    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping
    public String listar(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String editar,
            Model model) {

        List<Producto> productos = productoService.buscar(q);
        Producto seleccionado = editar == null ? new Producto() : productoService.obtener(editar);
        if (seleccionado == null) seleccionado = new Producto();

        model.addAttribute("productos", productos);
        model.addAttribute("producto", seleccionado);
        model.addAttribute("formatos", Formato.values());
        model.addAttribute("codigoOriginal", editar == null ? "" : editar);
        model.addAttribute("busqueda", q == null ? "" : q);
        return "productos";
    }

    @PostMapping("/guardar")
    public String guardar(
            @ModelAttribute Producto producto,
            @RequestParam(required = false) String codigoOriginal,
            RedirectAttributes redirect) {

        if (codigoOriginal == null || codigoOriginal.isBlank()) {
            redirect.addFlashAttribute("error", "Selecciona un producto existente para editar.");
            return "redirect:/productos";
        }

        try {
            productoService.guardar(producto, codigoOriginal);
            redirect.addFlashAttribute("mensaje", "Producto actualizado correctamente.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/productos";
    }
}
