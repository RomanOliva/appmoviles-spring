package com.example.mtickets.tickets.web;

import com.example.mtickets.tickets.seguridad.AuthUser;
import com.example.mtickets.tickets.servicio.EvidenciaService;
import com.example.mtickets.tickets.servicio.EvidenciaService.ArchivoEvidencia;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EvidenciaController {

    private final EvidenciaService servicio;

    public EvidenciaController(EvidenciaService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/api/evidencias/{id}/archivo")
    public ResponseEntity<Resource> archivo(@AuthenticationPrincipal AuthUser u, @PathVariable Long id) {
        ArchivoEvidencia a = servicio.archivo(u, id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(a.contentType()))
                .body(a.recurso());
    }
}
