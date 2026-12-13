package com.example.mtickets.tickets.web;

import com.example.mtickets.tickets.dto.Dtos.CatalogoDTO;
import com.example.mtickets.tickets.dto.Dtos.CatalogoRequest;
import com.example.mtickets.tickets.servicio.CatalogoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/catalogos")
public class CatalogoController {

    private final CatalogoService servicio;

    public CatalogoController(CatalogoService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/categorias")
    public List<CatalogoDTO> listarCategorias() {
        return servicio.listarCategorias();
    }

    @PostMapping("/categorias")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogoDTO crearCategoria(@Valid @RequestBody CatalogoRequest r) {
        return servicio.crearCategoria(r.nombre());
    }

    @PutMapping("/categorias/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public CatalogoDTO actualizarCategoria(@PathVariable Long id, @Valid @RequestBody CatalogoRequest r) {
        return servicio.actualizarCategoria(id, r.nombre());
    }

    @DeleteMapping("/categorias/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarCategoria(@PathVariable Long id) {
        servicio.eliminarCategoria(id);
    }

    @GetMapping("/ubicaciones")
    public List<CatalogoDTO> listarUbicaciones() {
        return servicio.listarUbicaciones();
    }

    @PostMapping("/ubicaciones")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogoDTO crearUbicacion(@Valid @RequestBody CatalogoRequest r) {
        return servicio.crearUbicacion(r.nombre());
    }

    @PutMapping("/ubicaciones/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public CatalogoDTO actualizarUbicacion(@PathVariable Long id, @Valid @RequestBody CatalogoRequest r) {
        return servicio.actualizarUbicacion(id, r.nombre());
    }

    @DeleteMapping("/ubicaciones/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarUbicacion(@PathVariable Long id) {
        servicio.eliminarUbicacion(id);
    }
}
