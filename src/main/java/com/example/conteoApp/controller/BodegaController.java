package com.example.conteoApp.controller;

import com.example.conteoApp.model.Bodega;
import com.example.conteoApp.model.Rack;
import com.example.conteoApp.model.NivelRack;
import com.example.conteoApp.service.BodegaService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;

@Controller
@RequestMapping("/bodegas")
public class BodegaController {

    private final BodegaService bodegaService;

    public BodegaController(BodegaService bodegaService) {
        this.bodegaService = bodegaService;
    }

    // =================================
    // LISTAR BODEGAS Y SELECCIONAR
    // =================================

    @GetMapping
    public String listar(
            @RequestParam(required = false) Long bodegaId,
            Model model) {

        var bodegas = bodegaService.listarBodegas();

        Bodega seleccionada = null;

        if (bodegaId != null) {
            seleccionada = bodegaService.obtenerBodega(bodegaId);
        }

        model.addAttribute("bodegas", bodegas);
        model.addAttribute("bodegaSeleccionada", seleccionada);
        model.addAttribute("bodega", new Bodega());

        model.addAttribute("rack", nuevoRack());

        model.addAttribute("modoEdicionBodega", false);
        model.addAttribute("modoEdicionRack", false);

        return "bodegas";
    }

    // =================================
    // EDITAR BODEGA
    // =================================

    @GetMapping("/editar/{id}")
    public String editar(
            @PathVariable Long id,
            Model model,
            RedirectAttributes redirect) {

        Bodega bodega = bodegaService.obtenerBodega(id);

        if (bodega == null) {
            redirect.addFlashAttribute("error",
                    "La bodega no existe.");

            return "redirect:/bodegas";
        }

        model.addAttribute("bodegas",
                bodegaService.listarBodegas());

        model.addAttribute("bodegaSeleccionada", bodega);
        model.addAttribute("bodega", bodega);
        model.addAttribute("rack", nuevoRack());

        model.addAttribute("modoEdicionBodega", true);
        model.addAttribute("modoEdicionRack", false);

        return "bodegas";
    }

    // =================================
    // GUARDAR BODEGA
    // =================================

    @PostMapping("/guardar")
    public String guardar(
            @ModelAttribute Bodega bodega,
            RedirectAttributes redirect) {

        try {

            Bodega guardada = bodegaService.guardarBodega(bodega);

            redirect.addAttribute("bodegaId", guardada.getId());

            redirect.addFlashAttribute("mensaje",
                    "Bodega guardada correctamente.");

        } catch (IllegalArgumentException e) {

            redirect.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/bodegas";
    }

    // =================================
    // ELIMINAR BODEGA
    // =================================

    @PostMapping("/eliminar/{id}")
    public String eliminar(
            @PathVariable Long id,
            RedirectAttributes redirect) {

        try {

            bodegaService.eliminarBodega(id);

            redirect.addFlashAttribute("mensaje",
                    "Bodega eliminada correctamente.");

        } catch (IllegalArgumentException e) {

            redirect.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/bodegas";
    }

    // =================================
    // EDITAR RACK
    // =================================

    @GetMapping("/{idBodega}/racks/editar/{idRack}")
    public String editarRack(
            @PathVariable Long idBodega,
            @PathVariable Long idRack,
            Model model,
            RedirectAttributes redirect) {

        Bodega bodega = bodegaService.obtenerBodega(idBodega);

        if (bodega == null) {
            redirect.addFlashAttribute("error",
                    "La bodega no existe.");

            return "redirect:/bodegas";
        }

        Rack rack = bodegaService.obtenerRack(bodega, idRack);

        if (rack == null) {
            redirect.addFlashAttribute("error",
                    "El rack no existe.");

            return "redirect:/bodegas";
        }

        model.addAttribute("bodegas",
                bodegaService.listarBodegas());

        model.addAttribute("bodegaSeleccionada", bodega);
        model.addAttribute("bodega", new Bodega());
        model.addAttribute("rack", rack);

        model.addAttribute("modoEdicionBodega", false);
        model.addAttribute("modoEdicionRack", true);

        return "bodegas";
    }

    // =================================
    // GUARDAR RACK
    // =================================

    @PostMapping("/{idBodega}/racks/guardar")
    public String guardarRack(
            @PathVariable Long idBodega,
            @ModelAttribute Rack rack,
            RedirectAttributes redirect) {

        try {

            bodegaService.guardarRack(idBodega, rack);

            redirect.addFlashAttribute("mensaje",
                    "Rack guardado correctamente.");

        } catch (IllegalArgumentException e) {

            redirect.addFlashAttribute("error", e.getMessage());
        }

        redirect.addAttribute("bodegaId", idBodega);

        return "redirect:/bodegas";
    }

    // =================================
    // ELIMINAR RACK
    // =================================

    @PostMapping("/{idBodega}/racks/eliminar/{idRack}")
    public String eliminarRack(
            @PathVariable Long idBodega,
            @PathVariable Long idRack,
            RedirectAttributes redirect) {

        try {

            bodegaService.eliminarRack(idBodega, idRack);

            redirect.addFlashAttribute("mensaje",
                    "Rack eliminado correctamente.");

        } catch (IllegalArgumentException e) {

            redirect.addFlashAttribute("error", e.getMessage());
        }

        redirect.addAttribute("bodegaId", idBodega);

        return "redirect:/bodegas";
    }

    // =================================
    // CREAR RACK VACÍO
    // =================================

    private Rack nuevoRack() {

        Rack rack = new Rack();

        rack.setNiveles(new ArrayList<>());

        rack.getNiveles().add(
                new NivelRack(1, 12)
        );

        return rack;
    }

    private void agregarResumen(Model model) {

        var bodegas = bodegaService.listarBodegas();

        int totalRacks = bodegas.stream()
                .mapToInt(b -> b.getRacks().size())
                .sum();

        long bodegasConRacks = bodegas.stream()
                .filter(Bodega::isUtilizaRacks)
                .count();

        model.addAttribute("totalRacks", totalRacks);
        model.addAttribute("bodegasConRacks", bodegasConRacks);
    }
}
