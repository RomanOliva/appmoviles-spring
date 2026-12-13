package com.example.mtickets.tickets.web;

import com.example.mtickets.tickets.dominio.Estado;
import com.example.mtickets.tickets.dominio.Periodo;
import com.example.mtickets.tickets.dominio.Prioridad;
import com.example.mtickets.tickets.dominio.TipoEvidencia;
import com.example.mtickets.tickets.dto.Dtos.*;
import com.example.mtickets.tickets.seguridad.AuthUser;
import com.example.mtickets.tickets.servicio.EvidenciaService;
import com.example.mtickets.tickets.servicio.TicketEliminacionService;
import com.example.mtickets.tickets.servicio.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService tickets;
    private final EvidenciaService evidencias;
    private final TicketEliminacionService eliminacion;

    public TicketController(TicketService tickets, EvidenciaService evidencias,
                            TicketEliminacionService eliminacion) {
        this.tickets = tickets;
        this.evidencias = evidencias;
        this.eliminacion = eliminacion;
    }

    @GetMapping
    public List<TicketDTO> listar(@AuthenticationPrincipal AuthUser u,
                                  @RequestParam(required = false) Estado estado,
                                  @RequestParam(required = false) Prioridad prioridad,
                                  @RequestParam(required = false) Long categoriaId,
                                  @RequestParam(required = false) Long ubicacionId,
                                  @RequestParam(required = false) Periodo periodo,
                                  @RequestParam(required = false) String q) {
        return tickets.listar(u, new FiltroTickets(estado, prioridad, categoriaId, ubicacionId, periodo, q));
    }

    @GetMapping("/resumen")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'DIRECTOR')")
    public Map<String, Long> resumen() {
        return tickets.resumen();
    }

    @GetMapping("/{id}")
    public TicketDetalleDTO obtener(@AuthenticationPrincipal AuthUser u, @PathVariable Long id) {
        return tickets.obtener(u, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketDTO crear(@AuthenticationPrincipal AuthUser u, @Valid @RequestBody CrearTicketRequest r) {
        return tickets.crear(u, r);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@AuthenticationPrincipal AuthUser u, @PathVariable Long id) {
        eliminacion.eliminar(u, id);
    }

    @PostMapping("/{id}/cancelar")
    public TicketDTO cancelar(@AuthenticationPrincipal AuthUser u, @PathVariable Long id,
                              @Valid @RequestBody MotivoRequest r) {
        return tickets.cancelar(u, id, r.motivo().trim());
    }

    @PostMapping("/{id}/confirmar")
    public TicketDTO confirmar(@AuthenticationPrincipal AuthUser u, @PathVariable Long id) {
        return tickets.confirmarSolucion(u, id);
    }

    @PostMapping("/{id}/rechazar")
    public TicketDTO rechazar(@AuthenticationPrincipal AuthUser u, @PathVariable Long id,
                              @Valid @RequestBody MotivoRequest r) {
        return tickets.rechazarSolucion(u, id, r.motivo().trim());
    }

    @PutMapping("/{id}/gestion")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public TicketDTO gestionar(@AuthenticationPrincipal AuthUser u, @PathVariable Long id,
                               @Valid @RequestBody GestionRequest r) {
        return tickets.gestionar(u, id, r);
    }

    @PostMapping("/{id}/iniciar")
    public TicketDTO iniciar(@AuthenticationPrincipal AuthUser u, @PathVariable Long id) {
        return tickets.iniciar(u, id);
    }

    @PostMapping("/{id}/materiales")
    public TicketDTO materiales(@AuthenticationPrincipal AuthUser u, @PathVariable Long id,
                                @Valid @RequestBody TextoRequest r) {
        return tickets.solicitarMateriales(u, id, r.texto().trim());
    }

    @PostMapping("/{id}/solucion")
    public TicketDTO solucion(@AuthenticationPrincipal AuthUser u, @PathVariable Long id,
                              @Valid @RequestBody AccionesRequest r) {
        return tickets.solucionar(u, id, r.acciones().trim());
    }

    @PostMapping("/{id}/devolver")
    public TicketDTO devolver(@AuthenticationPrincipal AuthUser u, @PathVariable Long id,
                              @Valid @RequestBody MotivoRequest r) {
        return tickets.devolver(u, id, r.motivo().trim());
    }

    @PostMapping("/{id}/comentarios")
    @ResponseStatus(HttpStatus.CREATED)
    public ComentarioDTO comentar(@AuthenticationPrincipal AuthUser u, @PathVariable Long id,
                                  @Valid @RequestBody TextoRequest r) {
        return tickets.comentar(u, id, r.texto());
    }

    @PostMapping(value = "/{id}/evidencias", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public EvidenciaDTO subirEvidencia(@AuthenticationPrincipal AuthUser u, @PathVariable Long id,
                                       @RequestParam("tipo") TipoEvidencia tipo,
                                       @RequestParam("archivo") MultipartFile archivo) {
        return evidencias.agregar(u, id, tipo, archivo);
    }
}
