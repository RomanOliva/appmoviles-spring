package com.example.mtickets.tickets.repositorio;

import com.example.mtickets.tickets.dominio.Comentario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComentarioRepository extends JpaRepository<Comentario, Long> {
    List<Comentario> findByTicketIdOrderByFechaAscIdAsc(Long ticketId);

    void deleteByTicketId(Long ticketId);
}
