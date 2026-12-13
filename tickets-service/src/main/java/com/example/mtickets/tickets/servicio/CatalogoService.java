package com.example.mtickets.tickets.servicio;

import com.example.mtickets.tickets.dominio.Categoria;
import com.example.mtickets.tickets.dominio.Ubicacion;
import com.example.mtickets.tickets.dto.Dtos.CatalogoDTO;
import com.example.mtickets.tickets.error.ApiException;
import com.example.mtickets.tickets.repositorio.CategoriaRepository;
import com.example.mtickets.tickets.repositorio.TicketRepository;
import com.example.mtickets.tickets.repositorio.UbicacionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CatalogoService {

    private final CategoriaRepository categorias;
    private final UbicacionRepository ubicaciones;
    private final TicketRepository tickets;

    public CatalogoService(CategoriaRepository categorias, UbicacionRepository ubicaciones, TicketRepository tickets) {
        this.categorias = categorias;
        this.ubicaciones = ubicaciones;
        this.tickets = tickets;
    }

    @Transactional(readOnly = true)
    public List<CatalogoDTO> listarCategorias() {
        return categorias.findAllByOrderByNombre().stream().map(CatalogoDTO::de).toList();
    }

    @Transactional
    public CatalogoDTO crearCategoria(String nombre) {
        String limpio = nombre.trim();
        if (categorias.existsByNombreIgnoreCase(limpio)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe una categoría con ese nombre");
        }
        Categoria c = new Categoria();
        c.setNombre(limpio);
        return CatalogoDTO.de(categorias.save(c));
    }

    @Transactional
    public CatalogoDTO actualizarCategoria(Long id, String nombre) {
        Categoria c = categorias.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "La categoría no existe"));
        String limpio = nombre.trim();
        if (!c.getNombre().equalsIgnoreCase(limpio) && categorias.existsByNombreIgnoreCase(limpio)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe una categoría con ese nombre");
        }
        c.setNombre(limpio);
        return CatalogoDTO.de(categorias.save(c));
    }

    @Transactional
    public void eliminarCategoria(Long id) {
        if (!categorias.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "La categoría no existe");
        }
        if (tickets.existsByCategoriaId(id)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "No se puede eliminar: hay tickets que usan esta categoría");
        }
        categorias.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<CatalogoDTO> listarUbicaciones() {
        return ubicaciones.findAllByOrderByNombre().stream().map(CatalogoDTO::de).toList();
    }

    @Transactional
    public CatalogoDTO crearUbicacion(String nombre) {
        String limpio = nombre.trim();
        if (ubicaciones.existsByNombreIgnoreCase(limpio)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe una ubicación con ese nombre");
        }
        Ubicacion u = new Ubicacion();
        u.setNombre(limpio);
        return CatalogoDTO.de(ubicaciones.save(u));
    }

    @Transactional
    public CatalogoDTO actualizarUbicacion(Long id, String nombre) {
        Ubicacion u = ubicaciones.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "La ubicación no existe"));
        String limpio = nombre.trim();
        if (!u.getNombre().equalsIgnoreCase(limpio) && ubicaciones.existsByNombreIgnoreCase(limpio)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe una ubicación con ese nombre");
        }
        u.setNombre(limpio);
        return CatalogoDTO.de(ubicaciones.save(u));
    }

    @Transactional
    public void eliminarUbicacion(Long id) {
        if (!ubicaciones.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "La ubicación no existe");
        }
        if (tickets.existsByUbicacionId(id)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "No se puede eliminar: hay tickets que usan esta ubicación");
        }
        ubicaciones.deleteById(id);
    }
}
