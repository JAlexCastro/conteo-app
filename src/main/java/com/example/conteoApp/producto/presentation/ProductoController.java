package com.example.conteoApp.producto.presentation;

import com.example.conteoApp.producto.domain.Formato;
import com.example.conteoApp.producto.application.ProductoService;
import com.example.conteoApp.producto.domain.Producto;
import com.example.conteoApp.producto.presentation.dto.ProductoForm;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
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
            @RequestParam(defaultValue = "false") boolean nuevo,
            Model model) {
        var productos = productoService.buscar(q);
        Producto seleccionado = editar == null ? null : productoService.obtener(editar);
        model.addAttribute("productos", productos);
        ProductoForm formulario = seleccionado == null ? new ProductoForm() : ProductoForm.from(seleccionado);
        if (seleccionado == null && model.asMap().get("productoPendiente") instanceof ProductoForm pendiente) {
            formulario = pendiente;
        }
        model.addAttribute("producto", formulario);
        model.addAttribute("modoNuevo", nuevo && seleccionado == null);
        model.addAttribute("formatos", Formato.values());
        model.addAttribute("productoSeleccionado", seleccionado != null);
        model.addAttribute("busqueda", q == null ? "" : q);
        return "productos/lista";
    }

    @PostMapping("/crear")
    public String crear(
            @Valid @ModelAttribute("producto") ProductoForm producto,
            BindingResult bindingResult,
            RedirectAttributes redirect) {
        String error;
        if (bindingResult.hasErrors()) {
            error = "Completa el código, la descripción y el formato con valores válidos.";
        } else {
            try {
                productoService.crear(producto.getCodigo(), producto.getNombre(), producto.getFormato());
                redirect.addFlashAttribute("mensaje", "Producto creado correctamente.");
                return "redirect:/productos";
            } catch (IllegalArgumentException ex) {
                error = ex.getMessage();
            } catch (DataIntegrityViolationException ex) {
                // Otro usuario creó el mismo código al mismo tiempo.
                error = "Ya existe un producto con ese código.";
            }
        }
        redirect.addFlashAttribute("error", error);
        redirect.addFlashAttribute("productoPendiente", producto);
        return "redirect:/productos?nuevo=true";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            productoService.eliminar(id);
            redirect.addFlashAttribute("mensaje", "Producto eliminado correctamente.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        } catch (DataIntegrityViolationException ex) {
            redirect.addFlashAttribute("error", "El producto recibió stock mientras lo eliminabas. Revisa Stock actual.");
        }
        return "redirect:/productos";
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
