package com.example.conteoApp.usuario.presentation;

import com.example.conteoApp.usuario.application.UsuarioManagementService;
import com.example.conteoApp.usuario.presentation.dto.UsuarioRequest;
import com.example.conteoApp.usuario.presentation.dto.UsuarioResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/usuarios")
public class UsuarioController {
    private final UsuarioManagementService service;
    public UsuarioController(UsuarioManagementService service) { this.service = service; }

    @GetMapping public List<UsuarioResponse> listar() { return service.listar(); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse crear(@Valid @RequestBody UsuarioRequest request) { return service.crear(request); }
    @PutMapping("/{id}")
    public UsuarioResponse actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioRequest request) { return service.actualizar(id, request); }
    @PutMapping("/{id}/password") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void password(@PathVariable Long id, @RequestBody PasswordReset request) { service.restablecerPassword(id, request.password()); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(@PathVariable Long id) { service.desactivar(id); }

    public record PasswordReset(String password) { }
}
