package com.example.conteoApp.producto.presentation;

import com.example.conteoApp.producto.domain.Formato;
import com.example.conteoApp.producto.application.ProductoService;
import com.example.conteoApp.producto.domain.Producto;
import com.example.conteoApp.producto.presentation.dto.ProductoForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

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
            @RequestParam(required = false) Long editar,
            Model model) {
        var productos = productoService.buscar(q);
        Producto seleccionado = editar == null ? null : productoService.obtener(editar);
        model.addAttribute("productos", productos);
        model.addAttribute("producto", seleccionado == null ? new ProductoForm() : ProductoForm.from(seleccionado));
        model.addAttribute("formatos", Formato.values());
        model.addAttribute("productoSeleccionado", seleccionado != null);
        model.addAttribute("busqueda", q == null ? "" : q);
        return "productos/lista";
    }

    @PostMapping("/{id}/guardar")
    public String guardar(
            @PathVariable Long id,
            @Valid @ModelAttribute("producto") ProductoForm producto,
            BindingResult bindingResult,
            RedirectAttributes redirect) {
        if (bindingResult.hasErrors()) {
            redirect.addFlashAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/productos?editar=" + id;
        }
        try {
            productoService.actualizar(id, producto.getCodigo(), producto.getNombre(), producto.getFormato());
            redirect.addFlashAttribute("mensaje", "Producto actualizado correctamente.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/productos";
    }
}
