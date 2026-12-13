package com.example.mtickets.tickets.dominio;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

public enum Periodo {
    HOY(0),
    SIETE_DIAS(6),
    TREINTA_DIAS(29);

    private final int diasAtras;

    Periodo(int diasAtras) {
        this.diasAtras = diasAtras;
    }

    public Instant desde(Clock clock) {
        return LocalDate.now(clock).minusDays(diasAtras).atStartOfDay(clock.getZone()).toInstant();
    }
}
