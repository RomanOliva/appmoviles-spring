package com.example.mtickets.tickets.repositorio;

import com.example.mtickets.tickets.dominio.Evidencia;
import com.example.mtickets.tickets.dominio.TipoEvidencia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EvidenciaRepository extends JpaRepository<Evidencia, Long> {
    List<Evidencia> findByTicketIdOrderByFechaAscIdAsc(Long ticketId);

    long countByTicketIdAndTipo(Long ticketId, TipoEvidencia tipo);
}
