package com.example.conteoApp.controller;

import com.example.conteoApp.model.Formato;
import com.example.conteoApp.model.StockItem;
import com.example.conteoApp.service.StockService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/productos")
public class ProductoController {

    private final StockService stockService;

    public ProductoController(StockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping
    public String listar(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long editar,
            Model model) {
        List<StockItem> productos = stockService.buscar(q);
        StockItem seleccionado = editar == null ? null : stockService.obtener(editar);
        model.addAttribute("productos", productos);
        model.addAttribute("producto", seleccionado == null ? new StockItem() : seleccionado);
        model.addAttribute("formatos", Formato.values());
        model.addAttribute("productoSeleccionado", seleccionado != null);
        model.addAttribute("busqueda", q == null ? "" : q);
        return "productos";
    }

    @PostMapping("/{id}/guardar")
    public String guardar(
            @PathVariable Long id,
            @ModelAttribute StockItem producto,
            RedirectAttributes redirect) {
        try {
            stockService.actualizar(id, producto);
            redirect.addFlashAttribute("mensaje", "Producto actualizado correctamente.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/productos";
    }
}
