package com.example.mtickets.tickets.servicio;

import com.example.mtickets.tickets.dominio.Evidencia;
import com.example.mtickets.tickets.dominio.Rol;
import com.example.mtickets.tickets.dominio.Ticket;
import com.example.mtickets.tickets.error.ApiException;
import com.example.mtickets.tickets.repositorio.ComentarioRepository;
import com.example.mtickets.tickets.repositorio.EvidenciaRepository;
import com.example.mtickets.tickets.repositorio.HistorialRepository;
import com.example.mtickets.tickets.repositorio.TicketRepository;
import com.example.mtickets.tickets.seguridad.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TicketEliminacionService {

    private final TicketRepository ticketRepo;
    private final ComentarioRepository comentarioRepo;
    private final HistorialRepository historialRepo;
    private final EvidenciaRepository evidenciaRepo;
    private final AlmacenArchivos almacen;

    public TicketEliminacionService(TicketRepository ticketRepo, ComentarioRepository comentarioRepo,
                                    HistorialRepository historialRepo, EvidenciaRepository evidenciaRepo,
                                    AlmacenArchivos almacen) {
        this.ticketRepo = ticketRepo;
        this.comentarioRepo = comentarioRepo;
        this.historialRepo = historialRepo;
        this.evidenciaRepo = evidenciaRepo;
        this.almacen = almacen;
    }

    @Transactional
    public void eliminar(AuthUser u, Long id) {
        if (u.rol() != Rol.ADMINISTRADOR) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Solo el administrador puede eliminar tickets");
        }
        Ticket t = ticketRepo.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "El ticket no existe"));

        List<Evidencia> evidencias = evidenciaRepo.findByTicketIdOrderByFechaAscIdAsc(id);

        comentarioRepo.deleteByTicketId(id);
        historialRepo.deleteByTicketId(id);
        evidenciaRepo.deleteAll(evidencias);
        ticketRepo.delete(t);

        evidencias.forEach(e -> almacen.eliminar(e.getArchivo()));
    }
}
