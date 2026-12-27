package com.example.conteoApp.reporte.presentation;

import com.example.conteoApp.reporte.domain.ComparacionStockItem;
import com.example.conteoApp.reporte.domain.ConteoProducto;
import com.example.conteoApp.reporte.domain.FiltroComparacion;
import com.example.conteoApp.inventario.domain.Inventario;
import com.example.conteoApp.reporte.application.ComparacionInventarioService;
import com.example.conteoApp.reporte.infrastructure.excel.ExcelComparacionStockService;
import com.example.conteoApp.inventario.application.InventarioService;
import com.example.conteoApp.shared.util.FormatoNumeroChile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.function.Function;

@Controller
@RequestMapping("/stock/comparar")
public class ComparacionStockController {
    private final InventarioService inventarioService;
    private final ComparacionInventarioService comparacionService;
    private final ExcelComparacionStockService excelService;

    public ComparacionStockController(InventarioService inventarioService,
                                      ComparacionInventarioService comparacionService,
                                      ExcelComparacionStockService excelService) {
        this.inventarioService = inventarioService;
        this.comparacionService = comparacionService;
        this.excelService = excelService;
    }

    @GetMapping
    public String comparar(@RequestParam(required = false) Long inventarioId, Model model) {
        List<Inventario> inventarios = inventarioService.listarInventarios();
        model.addAttribute("inventarios", inventarios);
        if (inventarioId != null) {
            Inventario inventario = inventarios.stream()
                    .filter(item -> item.getId().equals(inventarioId))
                    .findFirst().orElse(null);
            if (inventario == null) {
                model.addAttribute("error", "El inventario seleccionado ya no existe. Selecciona uno vigente.");
                model.addAttribute("inventarioId", null);
                return "reportes/comparar-stock";
            }
            List<ComparacionStockItem> comparacion = comparacionService.comparar(inventarioId);
            model.addAttribute("inventario", inventario);
            model.addAttribute("comparacion", comparacion);
            model.addAttribute("totalStock", totalStock(comparacion));
            model.addAttribute("totalInventariado", totalInventariado(comparacion));
            model.addAttribute("totalDiferencia", totalInventariado(comparacion).subtract(totalStock(comparacion)));
            model.addAttribute("totalStockChile", FormatoNumeroChile.formatear(totalStock(comparacion)));
            model.addAttribute("totalInventariadoChile", FormatoNumeroChile.formatear(totalInventariado(comparacion)));
            model.addAttribute("totalDiferenciaChile", FormatoNumeroChile.formatear(totalInventariado(comparacion).subtract(totalStock(comparacion))));
            model.addAttribute("usuarios", opciones(comparacion, ConteoProducto::usuario));
            model.addAttribute("bodegas", opciones(comparacion, ConteoProducto::bodega));
            model.addAttribute("formatos", comparacion.stream()
                    .map(ComparacionStockItem::getFormato)
                    .filter(java.util.Objects::nonNull)
                    .distinct()
                    .sorted()
                    .toList());
        }
        model.addAttribute("inventarioId", inventarioId);
        return "reportes/comparar-stock";
    }

    @GetMapping("/exportar")
    public ResponseEntity<byte[]> exportar(@RequestParam Long inventarioId,
                                           @ModelAttribute FiltroComparacion filtro) throws IOException {
        Inventario inventario = inventarioService.listarInventarios().stream()
                .filter(item -> item.getId().equals(inventarioId)).findFirst().orElse(null);
        if (inventario == null) return ResponseEntity.notFound().build();
        String filtros = filtro.descripcion();
        byte[] file = excelService.exportar(inventario.getNombre(), filtro,
                filtro.aplicar(comparacionService.comparar(inventarioId)));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=comparacion_inventario_" + inventarioId
                                + (filtros.isEmpty() ? "" : "_filtrado") + ".xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(file);
    }

    private List<String> opciones(List<ComparacionStockItem> items, Function<ConteoProducto, String> valor) {
        return items.stream().flatMap(item -> item.getConteos().stream()).map(valor).distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    private BigDecimal totalStock(List<ComparacionStockItem> items) {
        return items.stream().map(ComparacionStockItem::getStockInicial).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal totalInventariado(List<ComparacionStockItem> items) {
        return items.stream().map(ComparacionStockItem::getCantidadInventariada).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
