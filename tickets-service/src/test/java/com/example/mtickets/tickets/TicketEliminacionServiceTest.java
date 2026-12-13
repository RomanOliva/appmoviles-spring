package com.example.mtickets.tickets;

import com.example.mtickets.tickets.dominio.Evidencia;
import com.example.mtickets.tickets.dominio.Rol;
import com.example.mtickets.tickets.dominio.Ticket;
import com.example.mtickets.tickets.error.ApiException;
import com.example.mtickets.tickets.repositorio.ComentarioRepository;
import com.example.mtickets.tickets.repositorio.EvidenciaRepository;
import com.example.mtickets.tickets.repositorio.HistorialRepository;
import com.example.mtickets.tickets.repositorio.TicketRepository;
import com.example.mtickets.tickets.seguridad.AuthUser;
import com.example.mtickets.tickets.servicio.AlmacenArchivos;
import com.example.mtickets.tickets.servicio.TicketEliminacionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TicketEliminacionServiceTest {

    @Mock TicketRepository ticketRepo;
    @Mock ComentarioRepository comentarioRepo;
    @Mock HistorialRepository historialRepo;
    @Mock EvidenciaRepository evidenciaRepo;
    @Mock AlmacenArchivos almacen;

    private final AuthUser admin = new AuthUser(1L, Rol.ADMINISTRADOR, "Carlos", "TI", "tok");
    private final AuthUser andrea = new AuthUser(4L, Rol.SOLICITANTE, "Andrea", "Docente", "tok");
    private final AuthUser luis = new AuthUser(2L, Rol.RESPONSABLE, "Luis", "Auxiliar", "tok");

    private TicketEliminacionService servicio;

    @BeforeEach
    void init() {
        servicio = new TicketEliminacionService(ticketRepo, comentarioRepo, historialRepo, evidenciaRepo, almacen);
    }

    @Test
    void elAdminEliminaElTicketConTodoLoQueCuelgaDeEl() {
        Ticket t = new Ticket();
        t.setId(10L);
        Evidencia e1 = new Evidencia();
        e1.setArchivo("a.jpg");
        Evidencia e2 = new Evidencia();
        e2.setArchivo("b.png");
        List<Evidencia> evidencias = List.of(e1, e2);
        when(ticketRepo.findById(10L)).thenReturn(Optional.of(t));
        when(evidenciaRepo.findByTicketIdOrderByFechaAscIdAsc(10L)).thenReturn(evidencias);

        servicio.eliminar(admin, 10L);

        verify(comentarioRepo).deleteByTicketId(10L);
        verify(historialRepo).deleteByTicketId(10L);
        verify(evidenciaRepo).deleteAll(evidencias);
        verify(ticketRepo).delete(t);
        verify(almacen).eliminar("a.jpg");
        verify(almacen).eliminar("b.png");
    }

    @Test
    void unSolicitanteNoPuedeEliminar() {
        ApiException e = assertThrows(ApiException.class, () -> servicio.eliminar(andrea, 10L));
        assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
        verify(ticketRepo, never()).delete(any(Ticket.class));
    }

    @Test
    void unResponsableNoPuedeEliminar() {
        ApiException e = assertThrows(ApiException.class, () -> servicio.eliminar(luis, 10L));
        assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
    }

    @Test
    void eliminarUnTicketInexistenteDa404() {
        when(ticketRepo.findById(99L)).thenReturn(Optional.empty());
        ApiException e = assertThrows(ApiException.class, () -> servicio.eliminar(admin, 99L));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
        verify(comentarioRepo, never()).deleteByTicketId(any());
    }
}
