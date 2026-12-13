package com.example.mtickets.tickets;

import com.example.mtickets.tickets.dominio.*;
import com.example.mtickets.tickets.dto.Dtos.GestionRequest;
import com.example.mtickets.tickets.dto.Dtos.TicketDTO;
import com.example.mtickets.tickets.dto.Dtos.UsuarioResumen;
import com.example.mtickets.tickets.error.ApiException;
import com.example.mtickets.tickets.repositorio.*;
import com.example.mtickets.tickets.seguridad.AuthUser;
import com.example.mtickets.tickets.servicio.TicketService;
import com.example.mtickets.tickets.servicio.UsuariosClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TicketServiceTest {

    @Mock TicketRepository ticketRepo;
    @Mock ComentarioRepository comentarioRepo;
    @Mock HistorialRepository historialRepo;
    @Mock EvidenciaRepository evidenciaRepo;
    @Mock CategoriaRepository categoriaRepo;
    @Mock UbicacionRepository ubicacionRepo;
    @Mock UsuariosClient usuarios;

    private final Clock reloj = Clock.fixed(Instant.parse("2026-11-17T12:00:00Z"), ZoneId.of("America/Santiago"));

    private final AuthUser admin = new AuthUser(1L, Rol.ADMINISTRADOR, "Carlos", "TI", "tok");
    private final AuthUser luis = new AuthUser(2L, Rol.RESPONSABLE, "Luis", "Auxiliar", "tok");
    private final AuthUser andrea = new AuthUser(4L, Rol.SOLICITANTE, "Andrea", "Docente", "tok");
    private final AuthUser jorge = new AuthUser(5L, Rol.SOLICITANTE, "Jorge", "Docente", "tok");
    private final AuthUser directora = new AuthUser(7L, Rol.DIRECTOR, "Elena", "Directora", "tok");

    private TicketService servicio;
    private Categoria categoria;

    @BeforeEach
    void init() {
        servicio = new TicketService(ticketRepo, comentarioRepo, historialRepo, evidenciaRepo,
                categoriaRepo, ubicacionRepo, usuarios, reloj);
        categoria = new Categoria();
        categoria.setId(1L);
        categoria.setNombre("Electricidad");
        when(categoriaRepo.findById(1L)).thenReturn(Optional.of(categoria));
        when(ticketRepo.save(any(Ticket.class))).thenAnswer(i -> i.getArgument(0));
        when(usuarios.obtener(2L, "tok")).thenReturn(new UsuarioResumen(2L, "Luis", "Auxiliar", "RESPONSABLE", true));
    }

    private Ticket ticket(Estado estado) {
        Ubicacion ubicacion = new Ubicacion();
        ubicacion.setId(1L);
        ubicacion.setNombre("Biblioteca");
        Ticket t = new Ticket();
        t.setId(10L);
        t.setTitulo("Luz quemada");
        t.setDescripcion("No funciona la luz");
        t.setCategoria(categoria);
        t.setUbicacion(ubicacion);
        t.setSolicitanteId(4L);
        t.setSolicitanteNombre("Andrea");
        t.setResponsableId(2L);
        t.setResponsableNombre("Luis");
        t.setPrioridad(Prioridad.MEDIA);
        t.setEstado(estado);
        t.setFechaCreacion(reloj.instant());
        when(ticketRepo.findById(10L)).thenReturn(Optional.of(t));
        return t;
    }

    private void assertEstadoHttp(HttpStatus esperado, org.junit.jupiter.api.function.Executable accion) {
        ApiException e = assertThrows(ApiException.class, accion);
        assertEquals(esperado, e.getStatus());
    }

    @Test
    void director_puede_ver_cualquier_ticket() {
        ticket(Estado.ASIGNADO);
        assertEquals(10L, servicio.obtener(directora, 10L).ticket().id());
    }

    @Test
    void director_no_puede_crear_tickets() {
        var req = new com.example.mtickets.tickets.dto.Dtos.CrearTicketRequest("Luz", "No funciona", 1L, 1L, null);
        assertEstadoHttp(HttpStatus.FORBIDDEN, () -> servicio.crear(directora, req));
    }

    @Test
    void director_no_puede_cancelar_tickets() {
        ticket(Estado.PENDIENTE);
        assertEstadoHttp(HttpStatus.FORBIDDEN, () -> servicio.cancelar(directora, 10L, "motivo"));
    }

    @Test
    void director_no_puede_comentar() {
        ticket(Estado.ASIGNADO);
        assertEstadoHttp(HttpStatus.FORBIDDEN, () -> servicio.comentar(directora, 10L, "hola"));
    }

    @Test
    void responsable_asignado_inicia_el_trabajo() {
        ticket(Estado.ASIGNADO);
        TicketDTO r = servicio.iniciar(luis, 10L);
        assertEquals(Estado.EN_PROCESO, r.estado());
    }

    @Test
    void otro_usuario_no_puede_iniciar_el_ticket() {
        ticket(Estado.ASIGNADO);
        assertEstadoHttp(HttpStatus.FORBIDDEN, () -> servicio.iniciar(jorge, 10L));
    }

    @Test
    void no_se_puede_iniciar_un_ticket_que_no_esta_asignado() {
        ticket(Estado.PENDIENTE);
        assertEstadoHttp(HttpStatus.CONFLICT, () -> servicio.iniciar(luis, 10L));
    }

    @Test
    void responsable_devuelve_el_ticket_y_queda_sin_responsable() {
        Ticket t = ticket(Estado.EN_PROCESO);
        TicketDTO r = servicio.devolver(luis, 10L, "No tengo el repuesto");
        assertEquals(Estado.REVISADO, r.estado());
        assertNull(t.getResponsableId());
        assertNull(t.getFechaAsignacion());
    }

    @Test
    void solicitante_cancela_su_ticket_pendiente() {
        ticket(Estado.PENDIENTE);
        assertEquals(Estado.CANCELADO, servicio.cancelar(andrea, 10L, "Ya no es necesario").estado());
    }

    @Test
    void solicitante_no_cancela_un_ticket_ya_asignado() {
        ticket(Estado.ASIGNADO);
        assertEstadoHttp(HttpStatus.FORBIDDEN, () -> servicio.cancelar(andrea, 10L, "Ya no es necesario"));
    }

    @Test
    void solicitante_confirma_la_solucion_y_el_ticket_se_cierra() {
        Ticket t = ticket(Estado.SOLUCIONADO);
        TicketDTO r = servicio.confirmarSolucion(andrea, 10L);
        assertEquals(Estado.CERRADO, r.estado());
        assertNotNull(t.getFechaCierre());
    }

    @Test
    void otro_solicitante_no_puede_confirmar() {
        ticket(Estado.SOLUCIONADO);
        assertEstadoHttp(HttpStatus.FORBIDDEN, () -> servicio.confirmarSolucion(jorge, 10L));
    }

    @Test
    void rechazar_la_solucion_reabre_el_ticket() {
        Ticket t = ticket(Estado.SOLUCIONADO);
        t.setFechaSolucion(reloj.instant());
        TicketDTO r = servicio.rechazarSolucion(andrea, 10L, "Sigue sin funcionar");
        assertEquals(Estado.EN_PROCESO, r.estado());
        assertNull(t.getFechaSolucion());
    }

    @Test
    void solo_el_administrador_puede_gestionar() {
        ticket(Estado.PENDIENTE);
        var req = new GestionRequest(1L, Prioridad.ALTA, 2L, Estado.ASIGNADO);
        assertEstadoHttp(HttpStatus.FORBIDDEN, () -> servicio.gestionar(andrea, 10L, req));
    }

    @Test
    void asignar_un_responsable_deja_el_ticket_en_asignado() {
        Ticket t = ticket(Estado.PENDIENTE);
        t.setResponsableId(null);
        t.setResponsableNombre(null);
        var req = new GestionRequest(1L, Prioridad.ALTA, 2L, Estado.PENDIENTE);
        TicketDTO r = servicio.gestionar(admin, 10L, req);
        assertEquals(Estado.ASIGNADO, r.estado());
        assertEquals("Luis", r.responsable());
        assertNotNull(r.fechaAsignacion());
    }

    @Test
    void no_se_puede_asignar_sin_prioridad() {
        Ticket t = ticket(Estado.PENDIENTE);
        t.setResponsableId(null);
        t.setPrioridad(null);
        var req = new GestionRequest(1L, null, 2L, Estado.ASIGNADO);
        assertEstadoHttp(HttpStatus.BAD_REQUEST, () -> servicio.gestionar(admin, 10L, req));
    }

    @Test
    void no_se_puede_cerrar_un_ticket_que_no_esta_solucionado() {
        ticket(Estado.EN_PROCESO);
        var req = new GestionRequest(1L, Prioridad.MEDIA, 2L, Estado.CERRADO);
        assertEstadoHttp(HttpStatus.CONFLICT, () -> servicio.gestionar(admin, 10L, req));
    }

    @Test
    void responsable_inexistente_da_400() {
        Ticket t = ticket(Estado.PENDIENTE);
        t.setResponsableId(null);
        when(usuarios.obtener(9L, "tok")).thenReturn(null);
        var req = new GestionRequest(1L, Prioridad.ALTA, 9L, Estado.ASIGNADO);
        assertEstadoHttp(HttpStatus.BAD_REQUEST, () -> servicio.gestionar(admin, 10L, req));
    }

    @Test
    void un_solicitante_no_puede_ser_responsable() {
        Ticket t = ticket(Estado.PENDIENTE);
        t.setResponsableId(null);
        when(usuarios.obtener(4L, "tok")).thenReturn(new UsuarioResumen(4L, "Andrea", "Docente", "SOLICITANTE", true));
        var req = new GestionRequest(1L, Prioridad.ALTA, 4L, Estado.ASIGNADO);
        assertEstadoHttp(HttpStatus.BAD_REQUEST, () -> servicio.gestionar(admin, 10L, req));
    }

    @Test
    void un_ticket_cerrado_no_se_modifica() {
        ticket(Estado.CERRADO);
        var req = new GestionRequest(1L, Prioridad.ALTA, 2L, Estado.EN_PROCESO);
        assertEstadoHttp(HttpStatus.CONFLICT, () -> servicio.gestionar(admin, 10L, req));
    }

    @Test
    void quien_no_participa_no_puede_comentar() {
        ticket(Estado.EN_PROCESO);
        assertEstadoHttp(HttpStatus.FORBIDDEN, () -> servicio.comentar(jorge, 10L, "Hola"));
    }

    @Test
    void no_se_comenta_un_ticket_cerrado() {
        ticket(Estado.CERRADO);
        assertEstadoHttp(HttpStatus.CONFLICT, () -> servicio.comentar(andrea, 10L, "Gracias"));
    }

    @Test
    void quien_no_participa_no_puede_ver_el_detalle() {
        ticket(Estado.EN_PROCESO);
        assertEstadoHttp(HttpStatus.FORBIDDEN, () -> servicio.obtener(jorge, 10L));
    }
}
