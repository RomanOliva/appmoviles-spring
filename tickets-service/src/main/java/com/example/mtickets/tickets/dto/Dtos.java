package com.example.mtickets.tickets.dto;

import com.example.mtickets.tickets.dominio.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class Dtos {

    private Dtos() {
    }

    public record CrearTicketRequest(
            @NotBlank @Size(min = 5, max = 150) String titulo,
            @NotBlank @Size(min = 10, max = 2000) String descripcion,
            @NotNull Long categoriaId,
            @NotNull Long ubicacionId,
            @Size(max = 200) String detalleUbicacion) {
    }

    public record GestionRequest(
            @NotNull Long categoriaId,
            Prioridad prioridad,
            Long responsableId,
            @NotNull Estado estado) {
    }

    public record MotivoRequest(@NotBlank @Size(max = 1000) String motivo) {
    }

    public record TextoRequest(@NotBlank @Size(max = 1000) String texto) {
    }

    public record AccionesRequest(@NotBlank @Size(max = 1000) String acciones) {
    }

    public record CatalogoRequest(@NotBlank @Size(max = 100) String nombre) {
    }

    public record FiltroTickets(Estado estado, Prioridad prioridad, Long categoriaId, Long ubicacionId,
                                Periodo periodo, String q) {
    }

    public record CatalogoDTO(Long id, String nombre) {
        public static CatalogoDTO de(Categoria c) {
            return new CatalogoDTO(c.getId(), c.getNombre());
        }

        public static CatalogoDTO de(Ubicacion u) {
            return new CatalogoDTO(u.getId(), u.getNombre());
        }
    }

    public record TicketDTO(
            Long id, String codigo, String titulo, String descripcion,
            CatalogoDTO categoria, CatalogoDTO ubicacion, String detalleUbicacion,
            Long solicitanteId, String solicitante, String cargoSolicitante,
            Prioridad prioridad, Estado estado,
            Long responsableId, String responsable, String materiales,
            Instant fechaCreacion, Instant fechaAsignacion, Instant fechaSolucion, Instant fechaCierre) {

        public static TicketDTO de(Ticket t) {
            return new TicketDTO(
                    t.getId(), t.getCodigo(), t.getTitulo(), t.getDescripcion(),
                    CatalogoDTO.de(t.getCategoria()), CatalogoDTO.de(t.getUbicacion()), t.getDetalleUbicacion(),
                    t.getSolicitanteId(), t.getSolicitanteNombre(), t.getSolicitanteCargo(),
                    t.getPrioridad(), t.getEstado(),
                    t.getResponsableId(), t.getResponsableNombre(), t.getMateriales(),
                    t.getFechaCreacion(), t.getFechaAsignacion(), t.getFechaSolucion(), t.getFechaCierre());
        }
    }

    public record ComentarioDTO(Long id, Long autorId, String autor, Rol rol, String texto, Instant fecha) {
        public static ComentarioDTO de(Comentario c) {
            return new ComentarioDTO(c.getId(), c.getAutorId(), c.getAutorNombre(), c.getAutorRol(), c.getTexto(), c.getFecha());
        }
    }

    public record HistorialDTO(Estado estado, String usuario, Instant fecha) {
        public static HistorialDTO de(HistorialEstado h) {
            return new HistorialDTO(h.getEstado(), h.getUsuarioNombre(), h.getFecha());
        }
    }

    public record EvidenciaDTO(Long id, TipoEvidencia tipo, String nombreArchivo, Instant fecha, String url) {
        public static EvidenciaDTO de(Evidencia e) {
            return new EvidenciaDTO(e.getId(), e.getTipo(), e.getNombreOriginal(), e.getFecha(),
                    "/api/evidencias/" + e.getId() + "/archivo");
        }
    }

    public record TicketDetalleDTO(TicketDTO ticket, List<ComentarioDTO> comentarios,
                                   List<HistorialDTO> historial, List<EvidenciaDTO> evidencias) {
    }

    public record UsuarioResumen(Long id, String nombre, String cargo, String rol, boolean activo) {
    }
}
