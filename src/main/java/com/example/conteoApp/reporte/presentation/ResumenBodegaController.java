
package com.example.conteoApp.reporte.presentation;

import com.example.conteoApp.inventario.domain.Inventario;
import com.example.conteoApp.reporte.domain.ResumenBodega;
import com.example.conteoApp.inventario.application.InventarioService;
import com.example.conteoApp.reporte.application.ResumenBodegaService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/inventarios")
public class ResumenBodegaController {

    private final InventarioService inventarioService;
    private final ResumenBodegaService resumenBodegaService;

    public ResumenBodegaController(
            InventarioService inventarioService,
            ResumenBodegaService resumenBodegaService) {

        this.inventarioService = inventarioService;
        this.resumenBodegaService = resumenBodegaService;
    }

    /**
     * Muestra el consolidado de productos y ubicaciones
     * agrupados por bodega para un inventario.
     */
    @GetMapping("/{id}/resumen-bodegas")
    public String mostrarResumen(
            @PathVariable Long id,
            Model model) {

        Inventario inventario = inventarioService.obtenerInventario(id);

        List<ResumenBodega> resumenes =
                resumenBodegaService.generarResumen(id);

        // Calcula los indicadores generales del inventario.
        int totalBodegas = resumenes.size();

        int totalUbicaciones = resumenes.stream()
                .mapToInt(ResumenBodega::getTotalUbicaciones)
                .sum();

        int totalProductos = resumenes.stream()
                .mapToInt(ResumenBodega::getTotalProductos)
                .sum();

        var cantidadTotal = resumenes.stream()
                .map(ResumenBodega::getCantidadTotal)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        model.addAttribute("inventario", inventario);
        model.addAttribute("resumenes", resumenes);
        model.addAttribute("totalBodegas", totalBodegas);
        model.addAttribute("totalUbicaciones", totalUbicaciones);
        model.addAttribute("totalProductos", totalProductos);
        model.addAttribute("cantidadTotal", cantidadTotal);

        return "reportes/resumen-bodegas";
    }
}
