
package com.example.conteoApp.controller;

import com.example.conteoApp.model.Formato;
import com.example.conteoApp.model.Producto;
import com.example.conteoApp.service.ExcelProductoService;
import com.example.conteoApp.service.ProductoService;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.List;

@Controller
@RequestMapping("/productos")
public class ProductoController {

    private final ProductoService productoService;
    private final ExcelProductoService excelProductoService;

    public ProductoController(
            ProductoService productoService,
            ExcelProductoService excelProductoService) {
        this.productoService = productoService;
        this.excelProductoService = excelProductoService;
    }

    // Muestra el stock actual y permite buscar productos.
    @GetMapping
    public String listar(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String editar,
            Model model) {

        List<Producto> productos = productoService.buscar(q);

        Producto productoSeleccionado = editar == null
                ? new Producto()
                : productoService.obtener(editar);

        if (productoSeleccionado == null) {
            productoSeleccionado = new Producto();
        }

        model.addAttribute("productos", productos);
        model.addAttribute("producto", productoSeleccionado);
        model.addAttribute("formatos", Formato.values());
        model.addAttribute("codigoOriginal",
                editar == null ? "" : editar);
        model.addAttribute("busqueda", q == null ? "" : q);
        model.addAttribute("totalProductos", productoService.totalProductos());
        model.addAttribute("cantidadTotal", productoService.cantidadTotal());

        return "productos";
    }

    // Guarda un producto nuevo o actualiza uno existente.
    @PostMapping("/guardar")
    public String guardar(
            @ModelAttribute Producto producto,
            @RequestParam(required = false) String codigoOriginal,
            RedirectAttributes redirect) {

        try {
            productoService.guardar(producto, codigoOriginal);

            redirect.addFlashAttribute(
                    "mensaje", "Producto guardado correctamente.");

        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }

        return "redirect:/productos";
    }

    // Elimina un producto individual.
    @PostMapping("/eliminar/{codigo}")
    public String eliminar(
            @PathVariable String codigo,
            RedirectAttributes redirect) {

        productoService.eliminar(codigo);

        redirect.addFlashAttribute(
                "mensaje", "Producto eliminado correctamente.");

        return "redirect:/productos";
    }

    // Importa un Excel y reemplaza completamente el stock actual.
    @PostMapping("/importar")
    public String importar(
            @RequestParam("archivo") MultipartFile archivo,
            RedirectAttributes redirect) {

        try {
            List<Producto> nuevosProductos =
                    excelProductoService.importar(archivo);

            // El reemplazo ocurre solo después de validar el Excel completo.
            productoService.reemplazarTodos(nuevosProductos);

            redirect.addFlashAttribute(
                    "mensaje",
                    "Stock reemplazado correctamente. Productos importados: "
                            + nuevosProductos.size());

        } catch (IllegalArgumentException | IOException ex) {
            redirect.addFlashAttribute(
                    "error", ex.getMessage());
        }

        return "redirect:/productos";
    }

    // Descarga el stock actual en formato Excel.
    @GetMapping("/exportar")
    public ResponseEntity<byte[]> exportar() throws IOException {

        byte[] archivo = excelProductoService.exportar(
                productoService.listar());

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=stock_actual.xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(archivo);
    }

    // Elimina todos los productos del stock actual.
    @PostMapping("/eliminar-todos")
    public String eliminarTodos(RedirectAttributes redirect) {

        productoService.eliminarTodos();

        redirect.addFlashAttribute(
                "mensaje", "Se eliminó completamente el stock actual.");

        return "redirect:/productos";
    }
}
