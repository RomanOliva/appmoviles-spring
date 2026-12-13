package com.example.mtickets.tickets.servicio;

import com.example.mtickets.tickets.dominio.Estado;
import com.example.mtickets.tickets.dominio.Rol;
import com.example.mtickets.tickets.dominio.Ticket;
import com.example.mtickets.tickets.error.ApiException;
import com.example.mtickets.tickets.seguridad.AuthUser;
import org.springframework.http.HttpStatus;

import java.util.Objects;

final class Permisos {

    private Permisos() {
    }

    static boolean cerrado(Ticket t) {
        return t.getEstado() == Estado.CERRADO || t.getEstado() == Estado.CANCELADO;
    }

    static boolean esSolicitante(AuthUser u, Ticket t) {
        return Objects.equals(t.getSolicitanteId(), u.id());
    }

    static boolean esResponsable(AuthUser u, Ticket t) {
        return Objects.equals(t.getResponsableId(), u.id());
    }

    static boolean participa(AuthUser u, Ticket t) {
        return u.rol() == Rol.ADMINISTRADOR || esSolicitante(u, t) || esResponsable(u, t);
    }

    static void exigirLectura(AuthUser u, Ticket t) {
        if (u.rol() != Rol.DIRECTOR) {
            exigirAcceso(u, t);
        }
    }

    static void exigirAcceso(AuthUser u, Ticket t) {
        if (!participa(u, t)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "No tiene acceso a este ticket");
        }
    }

    static void exigirResponsable(AuthUser u, Ticket t) {
        if (!esResponsable(u, t)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Este ticket no está asignado a usted");
        }
    }

    static void exigirSolicitante(AuthUser u, Ticket t) {
        if (!esSolicitante(u, t)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Solo el solicitante puede realizar esta acción");
        }
    }
}
