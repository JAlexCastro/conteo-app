
package com.example.conteoApp.controller;

import com.example.conteoApp.model.*;
import com.example.conteoApp.service.BodegaService;
import com.example.conteoApp.service.InventarioService;
import com.example.conteoApp.service.ProductoService;
import com.example.conteoApp.service.ResumenBodegaService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/inventarios")
public class InventarioController {

    private final InventarioService inventarioService;
    private final BodegaService bodegaService;
    private final ProductoService productoService;
    private final ResumenBodegaService resumenBodegaService;

    public InventarioController(
            InventarioService inventarioService,
            BodegaService bodegaService,
            ProductoService productoService,
            ResumenBodegaService resumenBodegaService) {

        this.inventarioService = inventarioService;
        this.bodegaService = bodegaService;
        this.productoService = productoService;
        this.resumenBodegaService = resumenBodegaService;
    }

    // Lista todos los inventarios registrados.
    @GetMapping
    public String listar(Model model) {

        model.addAttribute(
                "inventarios",
                inventarioService.listarInventarios()
        );

        return "inventarios";
    }

    // Muestra el formulario para crear un inventario.
    @GetMapping("/nuevo")
    public String mostrarFormularioCrear(Model model) {

        model.addAttribute("inventario", new Inventario());

        return "inventario-form";
    }

    // Crea un inventario y guarda una fotografía del stock inicial.
    @PostMapping("/crear")
    public String crear(@RequestParam String nombre) {

        inventarioService.crearInventario(nombre);

        return "redirect:/inventarios";
    }

    // Muestra el detalle general de un inventario.
    @GetMapping("/{id}")
    public String detalle(
            @PathVariable Long id,
            Model model) {

        Inventario inventario =
                inventarioService.obtenerInventario(id);

        Map<Long, String> nombresBodegas =
                bodegaService.listarBodegas()
                        .stream()
                        .collect(Collectors.toMap(
                                Bodega::getId,
                                Bodega::getNombre
                        ));

        model.addAttribute("inventario", inventario);

        model.addAttribute(
                "avance",
                inventarioService.calcularAvance(id)
        );

        model.addAttribute(
                "bodegas",
                bodegaService.listarBodegas()
        );

        model.addAttribute("nombresBodegas", nombresBodegas);

        return "inventario-detalle";
    }

    // Abre el formulario para realizar un conteo físico.
    @GetMapping("/{id}/conteo")
    public String mostrarFormularioConteo(
            @PathVariable Long id,
            Model model) {

        Inventario inventario =
                inventarioService.obtenerInventario(id);

        if (inventario.getEstado() != EstadoInventario.EN_EJECUCION) {
            return "redirect:/inventarios/" + id;
        }

        model.addAttribute("inventario", inventario);
        model.addAttribute("bodegas", bodegaService.listarBodegas());
        model.addAttribute("productos", productoService.listar());

        return "conteo";
    }

    // Recibe y guarda los productos contados en una ubicación.
    @PostMapping("/{id}/conteos")
    public String registrarConteo(
            @PathVariable Long id,
            @ModelAttribute RegistroConteo registro) {

        inventarioService.registrarConteo(id, registro);

        return "redirect:/inventarios/" + id;
    }

    // Cierra el inventario para impedir nuevos conteos.
    @PostMapping("/{id}/cerrar")
    public String cerrar(@PathVariable Long id) {

        inventarioService.cerrarInventario(id);

        return "redirect:/inventarios/" + id;
    }

    // Elimina un inventario que todavía está en ejecución.
    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id) {

        inventarioService.eliminarInventario(id);

        return "redirect:/inventarios";
    }

    // Muestra el detalle de los productos de un registro de conteo.
    @GetMapping("/{id}/conteos/{registroId}/detalle")
    public String detalleConteo(
            @PathVariable Long id,
            @PathVariable Long registroId,
            Model model) {

        Inventario inventario =
                inventarioService.obtenerInventario(id);

        RegistroConteo registro = inventario.getRegistros()
                .stream()
                .filter(r -> r.getId().equals(registroId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el registro de conteo"
                ));

        Bodega bodega =
                bodegaService.obtenerBodega(registro.getBodegaId());

        Rack rack = null;

        if (registro.getRackId() != null && bodega != null) {
            rack = bodegaService.obtenerRack(
                    bodega,
                    registro.getRackId()
            );
        }

        model.addAttribute("inventario", inventario);
        model.addAttribute("registro", registro);
        model.addAttribute("bodega", bodega);
        model.addAttribute("rack", rack);

        return "conteo-registro-detalle";
    }


}
