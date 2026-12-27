package com.example.conteoApp.inventario.presentation;

import com.example.conteoApp.conteo.application.ConteoService;
import com.example.conteoApp.conteo.domain.RegistroConteo;
import com.example.conteoApp.conteo.presentation.dto.ConteoForm;
import com.example.conteoApp.conteo.presentation.dto.DetalleConteoForm;
import com.example.conteoApp.bodega.application.BodegaService;
import com.example.conteoApp.inventario.application.InventarioService;
import com.example.conteoApp.reporte.application.ResumenBodegaService;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InventarioControllerFailureTest {
    @Test
    void unaFallaDeBaseDeDatosVuelveAlFormularioConConflictoLegible() {
        ConteoService conteos = mock(ConteoService.class);
        when(conteos.registrarConteo(eq(7L), any(RegistroConteo.class), eq(false)))
                .thenThrow(new DataIntegrityViolationException("unique constraint"));
        InventarioController controller = new InventarioController(
                mock(InventarioService.class), conteos, mock(BodegaService.class), mock(ResumenBodegaService.class));
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();
        var authentication = new UsernamePasswordAuthenticationToken(
                "contador", "n/a", List.of(new SimpleGrantedAuthority("ROLE_CONTADOR")));

        ConteoForm form = new ConteoForm();
        form.setBodegaId(1L);
        DetalleConteoForm detail = new DetalleConteoForm();
        detail.setStockItemId(1L); detail.setCantidadFisica(java.math.BigDecimal.ONE);
        form.setDetalles(List.of(detail));
        String destination = controller.registrarConteo(7L, form, new org.springframework.validation.BeanPropertyBindingResult(form, "registro"), false, redirect, authentication);

        assertEquals("redirect:/inventarios/7/conteo", destination);
        assertTrue(redirect.getFlashAttributes().get("error").toString().contains("Recarga el inventario"));
    }
}
