package com.example.conteoApp.reporte.presentation;

import com.example.conteoApp.inventario.application.InventarioService;
import com.example.conteoApp.inventario.domain.Inventario;
import com.example.conteoApp.reporte.application.InventariadoService;
import com.example.conteoApp.reporte.infrastructure.excel.ExcelInventariadoService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.io.IOException;

@Controller
public class InventariadoController {
    private final InventarioService inventarioService;
    private final InventariadoService inventariadoService;
    private final ExcelInventariadoService excelService;

    public InventariadoController(InventarioService inventarioService, InventariadoService inventariadoService,
                                  ExcelInventariadoService excelService) {
        this.inventarioService = inventarioService;
        this.inventariadoService = inventariadoService;
        this.excelService = excelService;
    }

    @GetMapping("/inventarios/{id}/exportar")
    public ResponseEntity<byte[]> exportar(@PathVariable Long id) throws IOException {
        Inventario inventario = inventarioService.obtenerInventario(id);
        byte[] archivo = excelService.exportar(inventario.getNombre(), inventariadoService.listar(inventario));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=inventariado_" + id + ".xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(archivo);
    }
}
