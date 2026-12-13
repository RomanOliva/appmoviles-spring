package com.example.mtickets.tickets.servicio;

import com.example.mtickets.tickets.dominio.Evidencia;
import com.example.mtickets.tickets.dominio.Estado;
import com.example.mtickets.tickets.dominio.Ticket;
import com.example.mtickets.tickets.dominio.TipoEvidencia;
import com.example.mtickets.tickets.dto.Dtos.EvidenciaDTO;
import com.example.mtickets.tickets.error.ApiException;
import com.example.mtickets.tickets.repositorio.EvidenciaRepository;
import com.example.mtickets.tickets.repositorio.TicketRepository;
import com.example.mtickets.tickets.seguridad.AuthUser;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Clock;
import java.util.Map;

@Service
public class EvidenciaService {

    private static final Map<String, String> EXTENSIONES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp");
    private static final int MAX_POR_TIPO = 4;

    public record ArchivoEvidencia(Resource recurso, String contentType) {
    }

    private final TicketRepository ticketRepo;
    private final EvidenciaRepository evidenciaRepo;
    private final AlmacenArchivos almacen;
    private final Clock clock;

    public EvidenciaService(TicketRepository ticketRepo, EvidenciaRepository evidenciaRepo,
                            AlmacenArchivos almacen, Clock clock) {
        this.ticketRepo = ticketRepo;
        this.evidenciaRepo = evidenciaRepo;
        this.almacen = almacen;
        this.clock = clock;
    }

    @Transactional
    public EvidenciaDTO agregar(AuthUser u, Long ticketId, TipoEvidencia tipo, MultipartFile archivo) {
        Ticket t = ticketRepo.findById(ticketId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "El ticket no existe"));
        if (Permisos.cerrado(t)) {
            throw new ApiException(HttpStatus.CONFLICT, "El ticket ya está " + t.getEstado().etiqueta().toLowerCase());
        }

        switch (tipo) {
            case PROBLEMA -> Permisos.exigirSolicitante(u, t);
            case SOLUCION -> {
                Permisos.exigirResponsable(u, t);
                if (t.getEstado() != Estado.EN_PROCESO) {
                    throw new ApiException(HttpStatus.CONFLICT,
                            "Las fotos de la solución se suben mientras el ticket está en proceso");
                }
            }
        }

        if (archivo == null || archivo.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "El archivo está vacío");
        }
        String extension = EXTENSIONES.get(archivo.getContentType());
        if (extension == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Solo se aceptan imágenes JPEG, PNG o WebP");
        }
        if (evidenciaRepo.countByTicketIdAndTipo(ticketId, tipo) >= MAX_POR_TIPO) {
            throw new ApiException(HttpStatus.CONFLICT, "Máximo " + MAX_POR_TIPO + " fotos por tipo");
        }

        String guardado;
        try {
            guardado = almacen.guardar(archivo, extension);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar el archivo");
        }

        Evidencia e = new Evidencia();
        e.setTicketId(ticketId);
        e.setArchivo(guardado);
        e.setNombreOriginal(archivo.getOriginalFilename());
        e.setContentType(archivo.getContentType());
        e.setTipo(tipo);
        e.setUsuarioId(u.id());
        e.setFecha(clock.instant());
        return EvidenciaDTO.de(evidenciaRepo.save(e));
    }

    @Transactional(readOnly = true)
    public ArchivoEvidencia archivo(AuthUser u, Long evidenciaId) {
        Evidencia e = evidenciaRepo.findById(evidenciaId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "La evidencia no existe"));
        Ticket t = ticketRepo.findById(e.getTicketId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "El ticket no existe"));
        Permisos.exigirLectura(u, t);

        Resource recurso = almacen.cargar(e.getArchivo());
        if (!recurso.exists()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "El archivo ya no está disponible");
        }
        return new ArchivoEvidencia(recurso, e.getContentType());
    }
}
