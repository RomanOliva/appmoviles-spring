package com.example.mtickets.tickets.repositorio;

import com.example.mtickets.tickets.dominio.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {
    List<Categoria> findAllByOrderByNombre();

    boolean existsByNombreIgnoreCase(String nombre);
}
