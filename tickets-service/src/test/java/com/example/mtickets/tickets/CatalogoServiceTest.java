package com.example.mtickets.tickets;

import com.example.mtickets.tickets.dominio.Categoria;
import com.example.mtickets.tickets.dominio.Ubicacion;
import com.example.mtickets.tickets.dto.Dtos.CatalogoDTO;
import com.example.mtickets.tickets.error.ApiException;
import com.example.mtickets.tickets.repositorio.CategoriaRepository;
import com.example.mtickets.tickets.repositorio.TicketRepository;
import com.example.mtickets.tickets.repositorio.UbicacionRepository;
import com.example.mtickets.tickets.servicio.CatalogoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CatalogoServiceTest {

    @Mock CategoriaRepository categoriaRepo;
    @Mock UbicacionRepository ubicacionRepo;
    @Mock TicketRepository ticketRepo;

    private CatalogoService servicio;

    @BeforeEach
    void init() {
        servicio = new CatalogoService(categoriaRepo, ubicacionRepo, ticketRepo);
        when(categoriaRepo.save(any(Categoria.class))).thenAnswer(i -> i.getArgument(0));
        when(ubicacionRepo.save(any(Ubicacion.class))).thenAnswer(i -> i.getArgument(0));
    }

    private Categoria categoria(Long id, String nombre) {
        Categoria c = new Categoria();
        c.setId(id);
        c.setNombre(nombre);
        when(categoriaRepo.findById(id)).thenReturn(Optional.of(c));
        when(categoriaRepo.existsById(id)).thenReturn(true);
        return c;
    }

    private Ubicacion ubicacion(Long id, String nombre) {
        Ubicacion u = new Ubicacion();
        u.setId(id);
        u.setNombre(nombre);
        when(ubicacionRepo.findById(id)).thenReturn(Optional.of(u));
        when(ubicacionRepo.existsById(id)).thenReturn(true);
        return u;
    }

    private void assertHttp(HttpStatus esperado, org.junit.jupiter.api.function.Executable accion) {
        ApiException e = assertThrows(ApiException.class, accion);
        assertEquals(esperado, e.getStatus());
    }

    @Test
    void crearCategoriaGuardaElNombreSinEspacios() {
        CatalogoDTO dto = servicio.crearCategoria("  Seguridad  ");
        assertEquals("Seguridad", dto.nombre());
    }

    @Test
    void crearCategoriaDuplicadaDa409() {
        when(categoriaRepo.existsByNombreIgnoreCase("Aseo")).thenReturn(true);
        assertHttp(HttpStatus.CONFLICT, () -> servicio.crearCategoria("Aseo"));
        verify(categoriaRepo, never()).save(any());
    }

    @Test
    void actualizarCategoriaCambiaElNombre() {
        categoria(1L, "Aseo");
        CatalogoDTO dto = servicio.actualizarCategoria(1L, " Limpieza ");
        assertEquals("Limpieza", dto.nombre());
    }

    @Test
    void actualizarCategoriaPermiteCambiarSoloMayusculas() {
        categoria(1L, "aseo");
        when(categoriaRepo.existsByNombreIgnoreCase("Aseo")).thenReturn(true);
        assertEquals("Aseo", servicio.actualizarCategoria(1L, "Aseo").nombre());
    }

    @Test
    void actualizarCategoriaConNombreDeOtraDa409() {
        categoria(1L, "Aseo");
        when(categoriaRepo.existsByNombreIgnoreCase("Otro")).thenReturn(true);
        assertHttp(HttpStatus.CONFLICT, () -> servicio.actualizarCategoria(1L, "Otro"));
    }

    @Test
    void actualizarCategoriaInexistenteDa404() {
        when(categoriaRepo.findById(99L)).thenReturn(Optional.empty());
        assertHttp(HttpStatus.NOT_FOUND, () -> servicio.actualizarCategoria(99L, "X"));
    }

    @Test
    void eliminarCategoriaSinTicketsLaBorra() {
        categoria(1L, "Aseo");
        when(ticketRepo.existsByCategoriaId(1L)).thenReturn(false);
        servicio.eliminarCategoria(1L);
        verify(categoriaRepo).deleteById(1L);
    }

    @Test
    void eliminarCategoriaEnUsoDa409YNoBorra() {
        categoria(1L, "Aseo");
        when(ticketRepo.existsByCategoriaId(1L)).thenReturn(true);
        assertHttp(HttpStatus.CONFLICT, () -> servicio.eliminarCategoria(1L));
        verify(categoriaRepo, never()).deleteById(any());
    }

    @Test
    void eliminarCategoriaInexistenteDa404() {
        when(categoriaRepo.existsById(99L)).thenReturn(false);
        assertHttp(HttpStatus.NOT_FOUND, () -> servicio.eliminarCategoria(99L));
    }

    @Test
    void crearUbicacionDuplicadaDa409() {
        when(ubicacionRepo.existsByNombreIgnoreCase("Patio")).thenReturn(true);
        assertHttp(HttpStatus.CONFLICT, () -> servicio.crearUbicacion("Patio"));
    }

    @Test
    void actualizarUbicacionCambiaElNombre() {
        ubicacion(1L, "Patio");
        assertEquals("Cancha", servicio.actualizarUbicacion(1L, "Cancha").nombre());
    }

    @Test
    void actualizarUbicacionConNombreDeOtraDa409() {
        ubicacion(1L, "Patio");
        when(ubicacionRepo.existsByNombreIgnoreCase("Biblioteca")).thenReturn(true);
        assertHttp(HttpStatus.CONFLICT, () -> servicio.actualizarUbicacion(1L, "Biblioteca"));
    }

    @Test
    void eliminarUbicacionEnUsoDa409YNoBorra() {
        ubicacion(1L, "Patio");
        when(ticketRepo.existsByUbicacionId(1L)).thenReturn(true);
        assertHttp(HttpStatus.CONFLICT, () -> servicio.eliminarUbicacion(1L));
        verify(ubicacionRepo, never()).deleteById(any());
    }

    @Test
    void eliminarUbicacionSinTicketsLaBorra() {
        ubicacion(1L, "Patio");
        servicio.eliminarUbicacion(1L);
        verify(ubicacionRepo).deleteById(1L);
    }
}
