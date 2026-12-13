package com.example.mtickets.tickets.repositorio;

import com.example.mtickets.tickets.dominio.Ubicacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UbicacionRepository extends JpaRepository<Ubicacion, Long> {
    List<Ubicacion> findAllByOrderByNombre();

    boolean existsByNombreIgnoreCase(String nombre);
}
