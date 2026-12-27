
package com.example.conteoApp.stock.presentation;

import com.example.conteoApp.stock.domain.StockItem;
import com.example.conteoApp.stock.application.StockService;
import com.example.conteoApp.stock.infrastructure.excel.ExcelStockService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.List;

@Controller
@RequestMapping("/stock")
public class StockController {

    private final StockService stockService;
    private final ExcelStockService excelStockService;

    public StockController(
            StockService stockService,
            ExcelStockService excelStockService) {

        this.stockService = stockService;
        this.excelStockService = excelStockService;
    }

    // STOCK ACTUAL
    @GetMapping("/actual")
    public String actual(
            @RequestParam(required = false) String q,
            Model model) {

        List<StockItem> registros = stockService.buscar(q);

        model.addAttribute("stock", registros);
        model.addAttribute("busqueda", q == null ? "" : q);
        model.addAttribute("totalRegistros",
                stockService.totalRegistros());

        return "stock/actual";
    }

    // IMPORTAR EXCEL
    @PostMapping("/actual/importar")
    public String importar(
            @RequestParam("archivo") MultipartFile archivo,
            RedirectAttributes redirect) {

        try {

            List<StockItem> nuevosRegistros =
                    excelStockService.importar(archivo);

            stockService.reemplazarTodos(nuevosRegistros);

            redirect.addFlashAttribute(
                    "mensaje",
                    "Stock importado correctamente. Registros: "
                            + nuevosRegistros.size());

        } catch (IllegalArgumentException | IOException ex) {

            redirect.addFlashAttribute(
                    "error", ex.getMessage());
        }

        return "redirect:/stock/actual";
    }

    // ELIMINAR REGISTRO
    @PostMapping("/actual/eliminar/{id}")
    public String eliminar(
            @PathVariable Long id,
            RedirectAttributes redirect) {

        stockService.eliminar(id);

        redirect.addFlashAttribute(
                "mensaje", "Registro eliminado correctamente.");

        return "redirect:/stock/actual";
    }

    // ELIMINAR TODO EL STOCK
    @PostMapping("/actual/eliminar-todos")
    public String eliminarTodos(
            RedirectAttributes redirect) {

        stockService.eliminarTodos();

        redirect.addFlashAttribute(
                "mensaje", "Se eliminó todo el stock actual.");

        return "redirect:/stock/actual";
    }
}
