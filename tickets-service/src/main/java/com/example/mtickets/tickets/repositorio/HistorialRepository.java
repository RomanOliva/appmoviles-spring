package com.example.mtickets.tickets.repositorio;

import com.example.mtickets.tickets.dominio.HistorialEstado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistorialRepository extends JpaRepository<HistorialEstado, Long> {
    List<HistorialEstado> findByTicketIdOrderByFechaAscIdAsc(Long ticketId);

    void deleteByTicketId(Long ticketId);
}
