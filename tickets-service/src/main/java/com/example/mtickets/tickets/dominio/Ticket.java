package com.example.mtickets.tickets.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "tickets")
@Getter
@Setter
@NoArgsConstructor
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 20)
    private String codigo;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, length = 2000)
    private String descripcion;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    private Ubicacion ubicacion;

    @Column(length = 200)
    private String detalleUbicacion;

    @Column(nullable = false)
    private Long solicitanteId;

    @Column(nullable = false, length = 120)
    private String solicitanteNombre;

    @Column(length = 120)
    private String solicitanteCargo;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Prioridad prioridad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Estado estado = Estado.PENDIENTE;

    private Long responsableId;

    @Column(length = 120)
    private String responsableNombre;

    @Column(length = 1000)
    private String materiales;

    @Column(nullable = false)
    private Instant fechaCreacion;

    private Instant fechaAsignacion;
    private Instant fechaSolucion;
    private Instant fechaCierre;
}
