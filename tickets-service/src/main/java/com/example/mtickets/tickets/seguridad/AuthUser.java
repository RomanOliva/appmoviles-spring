package com.example.mtickets.tickets.seguridad;

import com.example.mtickets.tickets.dominio.Rol;

public record AuthUser(Long id, Rol rol, String nombre, String cargo, String token) {
}
