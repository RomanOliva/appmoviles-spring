package com.example.mtickets.usuarios.seguridad;

import com.example.mtickets.usuarios.dominio.Rol;

public record AuthUser(Long id, Rol rol, String nombre, String cargo, String token) {
}
