
package com.example.conteoApp.bodega.presentation;

import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.bodega.domain.Rack;
import com.example.conteoApp.bodega.domain.Ubicacion;
import com.example.conteoApp.bodega.application.BodegaService;
import com.example.conteoApp.bodega.presentation.dto.BodegaForm;
import com.example.conteoApp.bodega.presentation.dto.RackForm;
import com.example.conteoApp.bodega.presentation.dto.NivelRackForm;
import com.example.conteoApp.bodega.presentation.dto.UbicacionForm;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.conteoApp.bodega.infrastructure.excel.ExcelRackService;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

import java.util.ArrayList;

@Controller
@RequestMapping("/bodegas")
public class BodegaController {

    private final BodegaService bodegaService;

    private final ExcelRackService excelRackService;

    public BodegaController(
            BodegaService bodegaService,
            ExcelRackService excelRackService) {

        this.bodegaService = bodegaService;
        this.excelRackService = excelRackService;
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
        model.addAttribute("bodega", new BodegaForm());

        model.addAttribute("rack", nuevoRack());
        model.addAttribute("ubicacion", new UbicacionForm());

        model.addAttribute("modoEdicionBodega", false);
        model.addAttribute("modoEdicionRack", false);

        agregarResumen(model);

        return "bodegas/bodegas";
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
        model.addAttribute("bodega", BodegaForm.from(bodega));
        model.addAttribute("rack", nuevoRack());
        model.addAttribute("ubicacion", new UbicacionForm());

        model.addAttribute("modoEdicionBodega", true);
        model.addAttribute("modoEdicionRack", false);

        agregarResumen(model);

        return "bodegas/bodegas";
    }

    // =================================
    // GUARDAR BODEGA
    // =================================

    @PostMapping("/guardar")
    public String guardar(
            @ModelAttribute BodegaForm bodega,
            RedirectAttributes redirect) {

        try {

            Bodega guardada = bodegaService.guardarBodega(bodega.toDomain());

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
        model.addAttribute("bodega", new BodegaForm());
        model.addAttribute("rack", RackForm.from(rack));
        model.addAttribute("ubicacion", new UbicacionForm());

        model.addAttribute("modoEdicionBodega", false);
        model.addAttribute("modoEdicionRack", true);

        agregarResumen(model);

        return "bodegas/bodegas";
    }

    // =================================
    // GUARDAR RACK
    // =================================

    @PostMapping("/{idBodega}/racks/guardar")
    public String guardarRack(
            @PathVariable Long idBodega,
            @ModelAttribute RackForm rack,
            RedirectAttributes redirect) {

        try {

            bodegaService.guardarRack(idBodega, rack.toDomain());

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
    // GUARDAR UBICACION DIRECTA
    // =================================

    @PostMapping("/{idBodega}/ubicaciones/guardar")
    public String guardarUbicacionBodega(
            @PathVariable Long idBodega,
            @ModelAttribute UbicacionForm ubicacion,
            RedirectAttributes redirect) {

        try {

            bodegaService.guardarUbicacionBodega(
                    idBodega,
                    ubicacion.toDomain()
            );

            redirect.addFlashAttribute("mensaje",
                    "Ubicación guardada correctamente.");

        } catch (IllegalArgumentException e) {

            redirect.addFlashAttribute("error", e.getMessage());
        }

        redirect.addAttribute("bodegaId", idBodega);

        return "redirect:/bodegas";
    }

    // =================================
    // ELIMINAR UBICACION DIRECTA
    // =================================

    @PostMapping("/{idBodega}/ubicaciones/eliminar/{idUbicacion}")
    public String eliminarUbicacionBodega(
            @PathVariable Long idBodega,
            @PathVariable Long idUbicacion,
            RedirectAttributes redirect) {

        try {

            bodegaService.eliminarUbicacionBodega(
                    idBodega,
                    idUbicacion
            );

            redirect.addFlashAttribute("mensaje",
                    "Ubicación eliminada correctamente.");

        } catch (IllegalArgumentException e) {

            redirect.addFlashAttribute("error", e.getMessage());
        }

        redirect.addAttribute("bodegaId", idBodega);

        return "redirect:/bodegas";
    }

    // =================================
    // GUARDAR UBICACION EN RACK
    // =================================

    @PostMapping("/{idBodega}/racks/{idRack}/ubicaciones/guardar")
    public String guardarUbicacionRack(
            @PathVariable Long idBodega,
            @PathVariable Long idRack,
            @ModelAttribute UbicacionForm ubicacion,
            RedirectAttributes redirect) {

        try {

            bodegaService.guardarUbicacionRack(
                    idBodega,
                    idRack,
                    ubicacion.toDomain()
            );

            redirect.addFlashAttribute("mensaje",
                    "Ubicación guardada correctamente.");

        } catch (IllegalArgumentException e) {

            redirect.addFlashAttribute("error", e.getMessage());
        }

        redirect.addAttribute("bodegaId", idBodega);

        return "redirect:/bodegas";
    }

    // =================================
    // ELIMINAR UBICACION DE RACK
    // =================================

    @PostMapping("/{idBodega}/racks/{idRack}/ubicaciones/eliminar/{idUbicacion}")
    public String eliminarUbicacionRack(
            @PathVariable Long idBodega,
            @PathVariable Long idRack,
            @PathVariable Long idUbicacion,
            RedirectAttributes redirect) {

        try {

            bodegaService.eliminarUbicacionRack(
                    idBodega,
                    idRack,
                    idUbicacion
            );

            redirect.addFlashAttribute("mensaje",
                    "Ubicación eliminada correctamente.");

        } catch (IllegalArgumentException e) {

            redirect.addFlashAttribute("error", e.getMessage());
        }

        redirect.addAttribute("bodegaId", idBodega);

        return "redirect:/bodegas";
    }

    // =================================
    // CREAR RACK VACÍO
    // =================================

    private RackForm nuevoRack() {

        RackForm rack = new RackForm();

        rack.setNiveles(new ArrayList<>());

        NivelRackForm nivel = new NivelRackForm();
        nivel.setNumero("1");
        nivel.setCantidadPosiciones("P01");
        rack.getNiveles().add(nivel);

        return rack;
    }

    // =================================
    // RESUMEN
    // =================================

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


    @PostMapping("/importar")
    public String importar(
            @RequestParam("archivo") MultipartFile archivo,
            @RequestParam(required = false) Long bodegaId,
            RedirectAttributes redirect) {

        try {
            int cantidad = excelRackService.importar(archivo);

            redirect.addFlashAttribute(
                    "mensaje",
                    "Ubicaciones importadas correctamente: " + cantidad);

        } catch (IllegalArgumentException | IOException ex) {

            redirect.addFlashAttribute("error", ex.getMessage());
        }

        if (bodegaId != null) {
            redirect.addAttribute("bodegaId", bodegaId);
        }

        return "redirect:/bodegas";
    }


}
