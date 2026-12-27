
package com.example.conteoApp.inventario.presentation;
import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.bodega.domain.Rack;
import com.example.conteoApp.conteo.domain.DetalleConteo;
import com.example.conteoApp.conteo.domain.RegistroConteo;
import com.example.conteoApp.inventario.domain.EstadoInventario;
import com.example.conteoApp.inventario.domain.Inventario;


import com.example.conteoApp.conteo.domain.exception.UbicacionYaContadaException;
import com.example.conteoApp.bodega.application.BodegaService;
import com.example.conteoApp.inventario.application.InventarioService;
import com.example.conteoApp.conteo.application.ConteoService;
import com.example.conteoApp.conteo.presentation.dto.ConteoForm;
import com.example.conteoApp.conteo.presentation.dto.DetalleConteoForm;
import com.example.conteoApp.inventario.presentation.dto.InventarioForm;
import com.example.conteoApp.reporte.application.ResumenBodegaService;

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
    private final ConteoService conteoService;
    private final BodegaService bodegaService;
    private final ResumenBodegaService resumenBodegaService;

    public InventarioController(
            InventarioService inventarioService,
            ConteoService conteoService,
            BodegaService bodegaService,
            ResumenBodegaService resumenBodegaService) {

        this.inventarioService = inventarioService;
        this.conteoService = conteoService;
        this.bodegaService = bodegaService;
        this.resumenBodegaService = resumenBodegaService;
    }

    @GetMapping
    public String listar(Model model) {

        model.addAttribute(
                "inventarios",
                inventarioService.listarInventarios()
        );

        return "inventarios/lista";
    }

    @GetMapping("/contar")
    public String inventariosDisponiblesParaConteo(Model model) {
        model.addAttribute("inventarios", inventarioService.listarInventarios().stream()
                .filter(i -> i.getEstado() == EstadoInventario.EN_EJECUCION).toList());
        return "conteos/inventarios-contador";
    }

    @GetMapping("/nuevo")
    public String mostrarFormularioCrear(Model model) {

        model.addAttribute("inventario", new InventarioForm());

        return "inventarios/inventario-form";
    }

    @PostMapping("/crear")
    public String crear(@jakarta.validation.Valid @ModelAttribute("inventario") InventarioForm form,
                        org.springframework.validation.BindingResult bindingResult,
                        RedirectAttributes redirect) {
        if (bindingResult.hasErrors()) {
            redirect.addFlashAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/inventarios/nuevo";
        }
        try {
            inventarioService.crearInventario(form.getNombre());
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
            return "redirect:/inventarios/nuevo";
        }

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

        return "inventarios/inventario-detalle";
    }

    // FORMULARIO DE CONTEO FÍSICO
    @GetMapping("/{id}/conteo")
    public String mostrarFormularioConteo(
            @PathVariable Long id,
            Model model,
            Authentication authentication) {

        Inventario inventario =
                inventarioService.obtenerInventario(id);

        if (inventario.getEstado() != EstadoInventario.EN_EJECUCION) {
            return "redirect:/inventarios/" + id;
        }

        model.addAttribute("inventario", inventario);
        boolean administrador = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_MASTER")
                        || authority.getAuthority().equals("ROLE_FISCALIZADOR"));
        model.addAttribute("urlVolverInventarios", administrador ? "/inventarios" : "/inventarios/contar");
        Object registroPendiente = model.asMap().get("registroPendiente");
        ConteoForm formulario = registroPendiente instanceof ConteoForm
                ? (ConteoForm) registroPendiente : new ConteoForm();
        if (formulario.getDetalles() == null || formulario.getDetalles().isEmpty()) {
            formulario.setDetalles(new java.util.ArrayList<>(java.util.List.of(new DetalleConteoForm())));
        }
        // El código y el nombre visibles salen siempre del snapshot del inventario.
        formulario.getDetalles().forEach(detalle -> inventario.getStockInicial().stream()
                .filter(linea -> linea.getStockItemId().equals(detalle.getStockItemId()))
                .findFirst()
                .ifPresent(linea -> detalle.mostrarProducto(linea.getCodigo(), linea.getNombre())));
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
                // Cada producto aparece una vez, aunque el Excel lo traiga en varias líneas.
                java.util.List.copyOf(inventario.getStockInicial().stream()
                        .collect(Collectors.toMap(
                                linea -> linea.claveProducto(),
                                linea -> linea,
                                (primera, repetida) -> primera,
                                java.util.LinkedHashMap::new))
                        .values())
        );

        return "conteos/conteo";
    }

    @PostMapping("/{id}/conteos")
    public String registrarConteo(
            @PathVariable Long id,
            @ModelAttribute("registro") @jakarta.validation.Valid ConteoForm registro,
            org.springframework.validation.BindingResult bindingResult,
            @RequestParam(defaultValue = "false") boolean actualizarExistente,
            RedirectAttributes redirect,
            Authentication authentication) {

        try {
            if (bindingResult.hasErrors()) {
                redirect.addFlashAttribute("registroPendiente", registro);
                redirect.addFlashAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
                return "redirect:/inventarios/" + id + "/conteo";
            }
            conteoService.registrarConteo(id, registro.toDomain(), actualizarExistente);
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
        conteoService.eliminarConteo(id, registroId);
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

        return "conteos/registro-detalle";
    }
}
