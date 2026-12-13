package com.example.mtickets.usuarios.web;

import com.example.mtickets.usuarios.dominio.Rol;
import com.example.mtickets.usuarios.dto.Dtos.*;
import com.example.mtickets.usuarios.seguridad.AuthUser;
import com.example.mtickets.usuarios.servicio.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService servicio;

    public UsuarioController(UsuarioService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/me")
    public UsuarioDTO yo(@AuthenticationPrincipal AuthUser actor) {
        return servicio.yo(actor);
    }

    @PutMapping("/me")
    public UsuarioDTO actualizarPerfil(@AuthenticationPrincipal AuthUser actor,
                                       @Valid @RequestBody ActualizarPerfilRequest r) {
        return servicio.actualizarPerfil(actor, r);
    }

    @PutMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cambiarPassword(@AuthenticationPrincipal AuthUser actor, @Valid @RequestBody CambiarPasswordRequest r) {
        servicio.cambiarPassword(actor, r);
    }

    @GetMapping("/responsables")
    public List<UsuarioResumen> responsables() {
        return servicio.responsables();
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<UsuarioDTO> listar(@RequestParam(required = false) Rol rol) {
        return servicio.listar(rol);
    }

    @GetMapping("/{id}")
    public UsuarioResumen obtener(@PathVariable Long id) {
        return servicio.resumen(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDTO crear(@Valid @RequestBody CrearUsuarioRequest r) {
        return servicio.crear(r);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public UsuarioDTO actualizar(@AuthenticationPrincipal AuthUser actor, @PathVariable Long id,
                                 @Valid @RequestBody ActualizarUsuarioRequest r) {
        return servicio.actualizar(actor, id, r);
    }
}
