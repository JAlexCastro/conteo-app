
package com.example.conteoApp.controller;

import com.example.conteoApp.model.*;
import com.example.conteoApp.exception.UbicacionYaContadaException;
import com.example.conteoApp.service.BodegaService;
import com.example.conteoApp.service.InventarioService;
import com.example.conteoApp.service.ResumenBodegaService;

import org.springframework.stereotype.Controller;
import org.springframework.dao.DataAccessException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.core.Authentication;

import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/inventarios")
public class InventarioController {

    private final InventarioService inventarioService;
    private final BodegaService bodegaService;
    private final ResumenBodegaService resumenBodegaService;

    public InventarioController(
            InventarioService inventarioService,
            BodegaService bodegaService,
            ResumenBodegaService resumenBodegaService) {

        this.inventarioService = inventarioService;
        this.bodegaService = bodegaService;
        this.resumenBodegaService = resumenBodegaService;
    }

    @GetMapping
    public String listar(Model model) {

        model.addAttribute(
                "inventarios",
                inventarioService.listarInventarios()
        );

        return "inventarios";
    }

    @GetMapping("/contar")
    public String inventariosDisponiblesParaConteo(Model model) {
        model.addAttribute("inventarios", inventarioService.listarInventarios().stream()
                .filter(i -> i.getEstado() == EstadoInventario.EN_EJECUCION).toList());
        return "inventarios-contador";
    }

    @GetMapping("/nuevo")
    public String mostrarFormularioCrear(Model model) {

        model.addAttribute("inventario", new Inventario());

        return "inventario-form";
    }

    @PostMapping("/crear")
    public String crear(@RequestParam String nombre) {

        inventarioService.crearInventario(nombre);

        return "redirect:/inventarios";
    }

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

    // FORMULARIO DE CONTEO FÍSICO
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
        Object registroPendiente = model.asMap().get("registroPendiente");
        RegistroConteo formulario = registroPendiente instanceof RegistroConteo
                ? (RegistroConteo) registroPendiente : new RegistroConteo();
        if (formulario.getDetalles() == null || formulario.getDetalles().isEmpty()) {
            formulario.setDetalles(new java.util.ArrayList<>(java.util.List.of(new DetalleConteo())));
        }
        model.addAttribute("registro", formulario);
        model.addAttribute("confirmarActualizacion",
                Boolean.TRUE.equals(model.asMap().get("confirmarActualizacion")));
        model.addAttribute(
                "bodegas",
                bodegaService.listarBodegas()
        );

        // IMPORTANTE: usar la fotografía del inventario,
        // no el catálogo general de productos.
        model.addAttribute(
                "productos",
                inventario.getStockInicial()
        );

        return "conteo";
    }

    @PostMapping("/{id}/conteos")
    public String registrarConteo(
            @PathVariable Long id,
            @ModelAttribute RegistroConteo registro,
            @RequestParam(defaultValue = "false") boolean actualizarExistente,
            RedirectAttributes redirect,
            Authentication authentication) {

        try {
            inventarioService.registrarConteo(id, registro, actualizarExistente);
            redirect.addFlashAttribute("mensaje", actualizarExistente
                    ? "Conteo actualizado correctamente."
                    : "Conteo registrado correctamente.");
            boolean contador = authentication.getAuthorities().stream()
                    .anyMatch(authority -> authority.getAuthority().equals("ROLE_CONTADOR"));
            return contador ? "redirect:/inventarios/contar" : "redirect:/inventarios/" + id;
        } catch (UbicacionYaContadaException ex) {
            redirect.addFlashAttribute("registroPendiente", registro);
            redirect.addFlashAttribute("confirmarActualizacion", true);
            redirect.addFlashAttribute("mensaje", ex.getMessage());
            return "redirect:/inventarios/" + id + "/conteo";
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirect.addFlashAttribute("registroPendiente", registro);
            redirect.addFlashAttribute("confirmarActualizacion", false);
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/inventarios/" + id + "/conteo";
        } catch (DataAccessException ex) {
            redirect.addFlashAttribute("registroPendiente", registro);
            redirect.addFlashAttribute("confirmarActualizacion", false);
            redirect.addFlashAttribute("error", "No se pudo guardar el conteo porque los datos cambiaron. Recarga el inventario y vuelve a intentarlo.");
            return "redirect:/inventarios/" + id + "/conteo";
        }
    }

    @GetMapping("/{id}/conteos/sync")
    @ResponseBody
    public java.util.List<java.util.Map<String, Object>> sincronizarConteos(@PathVariable Long id) {
        return inventarioService.obtenerInventario(id).getRegistros().stream().map(registro -> {
            java.util.Map<String, Object> item = new java.util.LinkedHashMap<>();
            item.put("id", registro.getId());
            item.put("bodegaId", registro.getBodegaId());
            item.put("rackId", registro.getRackId());
            item.put("nivel", registro.getNivel());
            item.put("fila", registro.getFila());
            item.put("posicion", registro.getPosicion());
            item.put("userId", registro.getUserId());
            item.put("fechaRegistro", registro.getFechaRegistro());
            item.put("detalles", registro.getDetalles().stream().map(detalle -> java.util.Map.of(
                    "snapshotId", detalle.getSnapshotId(), "cantidad", detalle.getCantidadFisica(),
                    "lote", detalle.getLote() == null ? "" : detalle.getLote())).toList());
            return item;
        }).toList();
    }

    @PostMapping("/{id}/cerrar")
    public String cerrar(@PathVariable Long id) {

        inventarioService.cerrarInventario(id);

        return "redirect:/inventarios/" + id;
    }

    @PostMapping("/{id}/conteos/{registroId}/eliminar")
    public String eliminarConteo(
            @PathVariable Long id,
            @PathVariable Long registroId,
            RedirectAttributes redirect) {
        inventarioService.eliminarConteo(id, registroId);
        redirect.addFlashAttribute("mensaje", "Conteo eliminado correctamente.");
        return "redirect:/inventarios/" + id;
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id) {

        inventarioService.eliminarInventario(id);

        return "redirect:/inventarios";
    }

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
