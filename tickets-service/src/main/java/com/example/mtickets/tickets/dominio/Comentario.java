package com.example.mtickets.tickets.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "comentarios")
@Getter
@Setter
@NoArgsConstructor
public class Comentario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long ticketId;

    @Column(nullable = false)
    private Long autorId;

    @Column(nullable = false, length = 120)
    private String autorNombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol autorRol;

    @Column(nullable = false, length = 2000)
    private String texto;

    @Column(nullable = false)
    private Instant fecha;
}
