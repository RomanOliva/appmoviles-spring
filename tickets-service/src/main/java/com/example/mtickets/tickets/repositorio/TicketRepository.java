package com.example.mtickets.tickets.repositorio;

import com.example.mtickets.tickets.dominio.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {

    boolean existsByCategoriaId(Long categoriaId);

    boolean existsByUbicacionId(Long ubicacionId);

    @Query("select t.estado, count(t) from Ticket t group by t.estado")
    List<Object[]> contarPorEstado();
}
