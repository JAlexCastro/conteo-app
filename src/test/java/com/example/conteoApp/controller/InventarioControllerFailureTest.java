package com.example.conteoApp.controller;

import com.example.conteoApp.model.RegistroConteo;
import com.example.conteoApp.service.BodegaService;
import com.example.conteoApp.service.InventarioService;
import com.example.conteoApp.service.ResumenBodegaService;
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
        InventarioService inventarios = mock(InventarioService.class);
        when(inventarios.registrarConteo(eq(7L), any(RegistroConteo.class), eq(false)))
                .thenThrow(new DataIntegrityViolationException("unique constraint"));
        InventarioController controller = new InventarioController(
                inventarios, mock(BodegaService.class), mock(ResumenBodegaService.class));
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();
        var authentication = new UsernamePasswordAuthenticationToken(
                "contador", "n/a", List.of(new SimpleGrantedAuthority("ROLE_CONTADOR")));

        String destination = controller.registrarConteo(7L, new RegistroConteo(), false, redirect, authentication);

        assertEquals("redirect:/inventarios/7/conteo", destination);
        assertTrue(redirect.getFlashAttributes().get("error").toString().contains("Recarga el inventario"));
    }
}
