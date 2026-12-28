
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

        Object pendiente = model.asMap().get("registroPendiente");
        ConteoForm formulario = pendiente instanceof ConteoForm form ? form : new ConteoForm();
        if (formulario.getEnvioId() == null || formulario.getEnvioId().isBlank()) {
            formulario.setEnvioId(java.util.UUID.randomUUID().toString());
        }
        model.addAttribute("bodegas", bodegaService.listarBodegas());
        return mostrarConteo(inventario, formulario, model, authentication);
    }

    // CORRECCIÓN DE UN CONTEO EXISTENTE
    @GetMapping("/{id}/conteos/{registroId}/corregir")
    public String mostrarCorreccion(
            @PathVariable Long id,
            @PathVariable Long registroId,
            Model model,
            Authentication authentication,
            RedirectAttributes redirect) {

        Inventario inventario = inventarioService.obtenerInventario(id);
        RegistroConteo registro = inventario.getRegistros().stream()
                .filter(item -> item.getId().equals(registroId))
                .findFirst().orElse(null);
        if (registro == null || inventario.getEstado() != EstadoInventario.EN_EJECUCION) {
            redirect.addFlashAttribute("error", "Este conteo ya no se puede corregir.");
            return "redirect:/inventarios/" + id;
        }
        Object pendiente = model.asMap().get("registroPendiente");
        ConteoForm formulario = pendiente instanceof ConteoForm form ? form : ConteoForm.from(registro);
        model.addAttribute("correccionId", registroId);
        model.addAttribute("correccionUbicacion", describirUbicacion(registro));
        return mostrarConteo(inventario, formulario, model, authentication);
    }

    @PostMapping("/{id}/conteos/{registroId}/corregir")
    public String corregirConteo(
            @PathVariable Long id,
            @PathVariable Long registroId,
            @ModelAttribute("registro") @jakarta.validation.Valid ConteoForm registro,
            org.springframework.validation.BindingResult bindingResult,
            RedirectAttributes redirect) {

        String error;
        if (bindingResult.hasErrors()) {
            error = "Revisa los datos: cada fila necesita un producto y una cantidad válida.";
        } else {
            try {
                conteoService.corregirConteo(id, registroId, registro.getVersion(), registro.toDomain());
                redirect.addFlashAttribute("mensaje", "Conteo corregido correctamente.");
                return "redirect:/inventarios/" + id;
            } catch (IllegalArgumentException | IllegalStateException ex) {
                error = ex.getMessage();
            } catch (DataAccessException ex) {
                error = "No se pudo guardar la corrección porque los datos cambiaron. Vuelve a abrir el conteo.";
            }
        }
        redirect.addFlashAttribute("registroPendiente", registro);
        redirect.addFlashAttribute("error", error);
        return "redirect:/inventarios/" + id + "/conteos/" + registroId + "/corregir";
    }

    private String describirUbicacion(RegistroConteo registro) {
        Bodega bodega = bodegaService.obtenerBodega(registro.getBodegaId());
        if (bodega == null) return "Bodega no disponible";
        java.util.StringJoiner texto = new java.util.StringJoiner(" · ");
        texto.add(bodega.getNombre());
        Rack rack = registro.getRackId() == null ? null : bodegaService.obtenerRack(bodega, registro.getRackId());
        if (rack != null) texto.add("Rack " + rack.getCodigo());
        if (registro.getFila() != null) texto.add("ROW " + registro.getFila());
        if (registro.getPosicion() != null) texto.add("Pos. " + registro.getPosicion());
        return texto.toString();
    }

    private String mostrarConteo(Inventario inventario, ConteoForm formulario, Model model,
                                 Authentication authentication) {
        model.addAttribute("inventario", inventario);
        boolean administrador = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_MASTER")
                        || authority.getAuthority().equals("ROLE_FISCALIZADOR"));
        model.addAttribute("urlVolverInventarios", administrador ? "/inventarios" : "/inventarios/contar");
        if (formulario.getDetalles() == null || formulario.getDetalles().isEmpty()) {
            formulario.setDetalles(new java.util.ArrayList<>(java.util.List.of(new DetalleConteoForm())));
        }
        // El código y el nombre visibles salen siempre del snapshot del inventario.
        formulario.getDetalles().forEach(detalle -> inventario.getStockInicial().stream()
                .filter(linea -> linea.getStockItemId().equals(detalle.getStockItemId()))
                .findFirst()
                .ifPresent(linea -> detalle.mostrarProducto(linea.getCodigo(), linea.getNombre())));
        model.addAttribute("registro", formulario);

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
            RedirectAttributes redirect,
            Authentication authentication) {

        try {
            if (bindingResult.hasErrors()) {
                redirect.addFlashAttribute("registroPendiente", registro);
                redirect.addFlashAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
                return "redirect:/inventarios/" + id + "/conteo";
            }
            conteoService.registrarConteo(id, registro.toDomain());
            redirect.addFlashAttribute("mensaje", "Conteo registrado correctamente.");
            boolean contador = authentication.getAuthorities().stream()
                    .anyMatch(authority -> authority.getAuthority().equals("ROLE_CONTADOR"));
            return contador ? "redirect:/inventarios/contar" : "redirect:/inventarios/" + id;
        } catch (UbicacionYaContadaException ex) {
            redirect.addFlashAttribute("registroPendiente", registro);
            redirect.addFlashAttribute("error", ex.getMessage());
            redirect.addFlashAttribute("registroExistenteId", ex.getRegistroId());
            return "redirect:/inventarios/" + id + "/conteo";
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirect.addFlashAttribute("registroPendiente", registro);
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/inventarios/" + id + "/conteo";
        } catch (DataAccessException ex) {
            redirect.addFlashAttribute("registroPendiente", registro);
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
