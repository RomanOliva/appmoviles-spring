package com.example.mtickets.tickets.servicio;

import com.example.mtickets.tickets.dominio.*;
import com.example.mtickets.tickets.dto.Dtos.*;
import com.example.mtickets.tickets.error.ApiException;
import com.example.mtickets.tickets.repositorio.*;
import com.example.mtickets.tickets.seguridad.AuthUser;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class TicketService {

    private final TicketRepository ticketRepo;
    private final ComentarioRepository comentarioRepo;
    private final HistorialRepository historialRepo;
    private final EvidenciaRepository evidenciaRepo;
    private final CategoriaRepository categoriaRepo;
    private final UbicacionRepository ubicacionRepo;
    private final UsuariosClient usuarios;
    private final Clock clock;

    public TicketService(TicketRepository ticketRepo, ComentarioRepository comentarioRepo,
                         HistorialRepository historialRepo, EvidenciaRepository evidenciaRepo,
                         CategoriaRepository categoriaRepo, UbicacionRepository ubicacionRepo,
                         UsuariosClient usuarios, Clock clock) {
        this.ticketRepo = ticketRepo;
        this.comentarioRepo = comentarioRepo;
        this.historialRepo = historialRepo;
        this.evidenciaRepo = evidenciaRepo;
        this.categoriaRepo = categoriaRepo;
        this.ubicacionRepo = ubicacionRepo;
        this.usuarios = usuarios;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TicketDTO> listar(AuthUser u, FiltroTickets f) {
        Specification<Ticket> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();

            switch (u.rol()) {
                case SOLICITANTE -> p.add(cb.equal(root.get("solicitanteId"), u.id()));
                case RESPONSABLE -> p.add(cb.equal(root.get("responsableId"), u.id()));
                case ADMINISTRADOR, DIRECTOR -> {
                }
            }

            if (f.estado() != null) p.add(cb.equal(root.get("estado"), f.estado()));
            if (f.prioridad() != null) p.add(cb.equal(root.get("prioridad"), f.prioridad()));
            if (f.categoriaId() != null) p.add(cb.equal(root.get("categoria").get("id"), f.categoriaId()));
            if (f.ubicacionId() != null) p.add(cb.equal(root.get("ubicacion").get("id"), f.ubicacionId()));
            if (f.periodo() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<Instant>get("fechaCreacion"), f.periodo().desde(clock)));
            }
            if (f.q() != null && !f.q().isBlank()) {
                String like = "%" + f.q().trim().toLowerCase() + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.<String>get("codigo")), like),
                        cb.like(cb.lower(root.<String>get("titulo")), like),
                        cb.like(cb.lower(root.get("ubicacion").<String>get("nombre")), like)));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };

        return ticketRepo.findAll(spec, Sort.by(Sort.Direction.DESC, "fechaCreacion", "id"))
                .stream().map(TicketDTO::de).toList();
    }

    @Transactional(readOnly = true)
    public TicketDetalleDTO obtener(AuthUser u, Long id) {
        Ticket t = buscar(id);
        Permisos.exigirLectura(u, t);
        return new TicketDetalleDTO(
                TicketDTO.de(t),
                comentarioRepo.findByTicketIdOrderByFechaAscIdAsc(id).stream().map(ComentarioDTO::de).toList(),
                historialRepo.findByTicketIdOrderByFechaAscIdAsc(id).stream().map(HistorialDTO::de).toList(),
                evidenciaRepo.findByTicketIdOrderByFechaAscIdAsc(id).stream().map(EvidenciaDTO::de).toList());
    }

    @Transactional(readOnly = true)
    public Map<String, Long> resumen() {
        Map<String, Long> resultado = new LinkedHashMap<>();
        for (Estado e : Estado.values()) resultado.put(e.name(), 0L);
        for (Object[] fila : ticketRepo.contarPorEstado()) {
            resultado.put(((Estado) fila[0]).name(), (Long) fila[1]);
        }
        return resultado;
    }

    @Transactional
    public TicketDTO crear(AuthUser u, CrearTicketRequest r) {
        if (u.rol() != Rol.SOLICITANTE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Solo un solicitante puede crear tickets");
        }
        Categoria categoria = categoriaRepo.findById(r.categoriaId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "La categoría no existe"));
        Ubicacion ubicacion = ubicacionRepo.findById(r.ubicacionId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "La ubicación no existe"));

        Ticket t = new Ticket();
        t.setTitulo(r.titulo().trim());
        t.setDescripcion(r.descripcion().trim());
        t.setCategoria(categoria);
        t.setUbicacion(ubicacion);
        t.setDetalleUbicacion(r.detalleUbicacion() == null ? "" : r.detalleUbicacion().trim());
        t.setSolicitanteId(u.id());
        t.setSolicitanteNombre(u.nombre());
        t.setSolicitanteCargo(u.cargo());
        t.setEstado(Estado.PENDIENTE);
        t.setFechaCreacion(clock.instant());
        t = ticketRepo.save(t);

        t.setCodigo("MP-" + String.format("%04d", t.getId()));
        t = ticketRepo.save(t);
        registrarHistorial(t.getId(), Estado.PENDIENTE, u);
        return TicketDTO.de(t);
    }

    @Transactional
    public TicketDTO cancelar(AuthUser u, Long id, String motivo) {
        Ticket t = buscar(id);
        exigirAbierto(t);

        boolean permitido = switch (u.rol()) {
            case ADMINISTRADOR -> true;
            case SOLICITANTE -> Permisos.esSolicitante(u, t)
                    && (t.getEstado() == Estado.PENDIENTE || t.getEstado() == Estado.REVISADO);
            case RESPONSABLE, DIRECTOR -> false;
        };
        if (!permitido) {
            throw new ApiException(HttpStatus.FORBIDDEN, "No puede cancelar este ticket en su estado actual");
        }

        aplicarEstado(t, Estado.CANCELADO, u);
        registrarComentario(id, u, "Ticket cancelado. Motivo: " + motivo);
        return TicketDTO.de(ticketRepo.save(t));
    }

    @Transactional
    public TicketDTO confirmarSolucion(AuthUser u, Long id) {
        Ticket t = buscar(id);
        Permisos.exigirSolicitante(u, t);
        exigirEstado(t, Estado.SOLUCIONADO, "El ticket aún no está solucionado");

        t.setFechaCierre(clock.instant());
        aplicarEstado(t, Estado.CERRADO, u);
        registrarComentario(id, u, "El solicitante confirmó la solución.");
        return TicketDTO.de(ticketRepo.save(t));
    }

    @Transactional
    public TicketDTO rechazarSolucion(AuthUser u, Long id, String motivo) {
        Ticket t = buscar(id);
        Permisos.exigirSolicitante(u, t);
        exigirEstado(t, Estado.SOLUCIONADO, "El ticket aún no está solucionado");

        t.setFechaSolucion(null);
        aplicarEstado(t, Estado.EN_PROCESO, u);
        registrarComentario(id, u, "El solicitante rechazó la solución: " + motivo);
        return TicketDTO.de(ticketRepo.save(t));
    }

    @Transactional
    public TicketDTO gestionar(AuthUser u, Long id, GestionRequest r) {
        if (u.rol() != Rol.ADMINISTRADOR) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Solo el administrador puede gestionar tickets");
        }
        Ticket t = buscar(id);
        if (Permisos.cerrado(t)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "El ticket ya está " + t.getEstado().etiqueta().toLowerCase() + " y no puede modificarse");
        }
        Categoria categoria = categoriaRepo.findById(r.categoriaId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "La categoría no existe"));

        boolean cambioResponsable = !Objects.equals(r.responsableId(), t.getResponsableId());
        UsuarioResumen responsable = null;
        if (cambioResponsable && r.responsableId() != null) {
            responsable = validarResponsable(r.responsableId(), u.token());
        }

        Estado estado = r.estado();
        if (cambioResponsable && r.responsableId() != null
                && (estado == Estado.PENDIENTE || estado == Estado.REVISADO)) {
            estado = Estado.ASIGNADO;
        }

        boolean requiereResponsable = estado == Estado.ASIGNADO || estado == Estado.EN_PROCESO
                || estado == Estado.SOLUCIONADO;
        if (requiereResponsable && r.responsableId() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Debe asignar un responsable para el estado \"" + estado.etiqueta() + "\"");
        }
        if (estado == Estado.ASIGNADO && r.prioridad() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Defina la prioridad antes de asignar el ticket");
        }
        if (estado == Estado.CERRADO && t.getEstado() != Estado.SOLUCIONADO) {
            throw new ApiException(HttpStatus.CONFLICT, "Solo se puede cerrar un ticket que esté solucionado");
        }

        Instant ahora = clock.instant();
        t.setCategoria(categoria);
        t.setPrioridad(r.prioridad());
        if (cambioResponsable) {
            t.setResponsableId(r.responsableId());
            t.setResponsableNombre(responsable != null ? responsable.nombre() : null);
            if (responsable != null) t.setFechaAsignacion(ahora);
        }
        if (estado == Estado.SOLUCIONADO && t.getEstado() != Estado.SOLUCIONADO) t.setFechaSolucion(ahora);
        if (estado == Estado.CERRADO) t.setFechaCierre(ahora);

        aplicarEstado(t, estado, u);
        if (cambioResponsable && responsable != null) {
            registrarComentario(id, u, "Ticket asignado a " + responsable.nombre() + ".");
        }
        return TicketDTO.de(ticketRepo.save(t));
    }

    @Transactional
    public TicketDTO iniciar(AuthUser u, Long id) {
        Ticket t = buscar(id);
        Permisos.exigirResponsable(u, t);
        exigirEstado(t, Estado.ASIGNADO, "Solo se puede iniciar un ticket que esté asignado");
        aplicarEstado(t, Estado.EN_PROCESO, u);
        return TicketDTO.de(ticketRepo.save(t));
    }

    @Transactional
    public TicketDTO solicitarMateriales(AuthUser u, Long id, String texto) {
        Ticket t = buscar(id);
        Permisos.exigirResponsable(u, t);
        exigirEstado(t, Estado.EN_PROCESO, "Solo puede pedir materiales mientras el ticket está en proceso");
        t.setMateriales(texto);
        registrarComentario(id, u, "Requiere materiales o información: " + texto);
        return TicketDTO.de(ticketRepo.save(t));
    }

    @Transactional
    public TicketDTO solucionar(AuthUser u, Long id, String acciones) {
        Ticket t = buscar(id);
        Permisos.exigirResponsable(u, t);
        exigirEstado(t, Estado.EN_PROCESO, "Solo se puede solucionar un ticket que esté en proceso");

        t.setFechaSolucion(clock.instant());
        aplicarEstado(t, Estado.SOLUCIONADO, u);
        registrarComentario(id, u, "Acciones realizadas: " + acciones);
        return TicketDTO.de(ticketRepo.save(t));
    }

    @Transactional
    public TicketDTO devolver(AuthUser u, Long id, String motivo) {
        Ticket t = buscar(id);
        Permisos.exigirResponsable(u, t);
        if (t.getEstado() != Estado.ASIGNADO && t.getEstado() != Estado.EN_PROCESO) {
            throw new ApiException(HttpStatus.CONFLICT, "Solo se puede devolver un ticket asignado o en proceso");
        }
        t.setResponsableId(null);
        t.setResponsableNombre(null);
        t.setFechaAsignacion(null);
        aplicarEstado(t, Estado.REVISADO, u);
        registrarComentario(id, u, "Ticket devuelto al administrador: " + motivo);
        return TicketDTO.de(ticketRepo.save(t));
    }

    @Transactional
    public ComentarioDTO comentar(AuthUser u, Long id, String texto) {
        Ticket t = buscar(id);
        Permisos.exigirAcceso(u, t);
        exigirAbierto(t);
        return ComentarioDTO.de(registrarComentario(id, u, texto.trim()));
    }

    private Ticket buscar(Long id) {
        return ticketRepo.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "El ticket no existe"));
    }

    private void exigirAbierto(Ticket t) {
        if (Permisos.cerrado(t)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "El ticket ya está " + t.getEstado().etiqueta().toLowerCase());
        }
    }

    private void exigirEstado(Ticket t, Estado esperado, String mensaje) {
        if (t.getEstado() != esperado) {
            throw new ApiException(HttpStatus.CONFLICT, mensaje);
        }
    }

    private UsuarioResumen validarResponsable(Long id, String token) {
        UsuarioResumen r = usuarios.obtener(id, token);
        if (r == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "El responsable no existe");
        }
        if (!r.activo() || "SOLICITANTE".equals(r.rol())) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "El responsable debe ser personal de TI o de mantención y estar activo");
        }
        return r;
    }

    private void aplicarEstado(Ticket t, Estado nuevo, AuthUser actor) {
        if (t.getEstado() != nuevo) {
            t.setEstado(nuevo);
            registrarHistorial(t.getId(), nuevo, actor);
        }
    }

    private void registrarHistorial(Long ticketId, Estado estado, AuthUser actor) {
        HistorialEstado h = new HistorialEstado();
        h.setTicketId(ticketId);
        h.setEstado(estado);
        h.setUsuarioId(actor.id());
        h.setUsuarioNombre(actor.nombre());
        h.setFecha(clock.instant());
        historialRepo.save(h);
    }

    private Comentario registrarComentario(Long ticketId, AuthUser actor, String texto) {
        Comentario c = new Comentario();
        c.setTicketId(ticketId);
        c.setAutorId(actor.id());
        c.setAutorNombre(actor.nombre());
        c.setAutorRol(actor.rol());
        c.setTexto(texto);
        c.setFecha(clock.instant());
        Comentario guardado = comentarioRepo.save(c);
        return guardado != null ? guardado : c;
    }
}
