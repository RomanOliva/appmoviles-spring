package com.example.mtickets.usuarios.seguridad;

import com.example.mtickets.usuarios.dominio.Rol;
import com.example.mtickets.usuarios.dominio.Usuario;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRETO = "una-clave-de-prueba-con-mas-de-32-caracteres";

    private Usuario usuario() {
        Usuario u = new Usuario();
        u.setId(7L);
        u.setNombre("Luis Pérez");
        u.setCargo("Auxiliar");
        u.setRol(Rol.RESPONSABLE);
        return u;
    }

    @Test
    void tokenValidoConservaIdRolYNombre() {
        JwtService jwt = new JwtService(SECRETO, 1);
        AuthUser leido = jwt.validar(jwt.crearToken(usuario())).orElseThrow();
        assertEquals(7L, leido.id());
        assertEquals(Rol.RESPONSABLE, leido.rol());
        assertEquals("Luis Pérez", leido.nombre());
        assertEquals("Auxiliar", leido.cargo());
    }

    @Test
    void tokenFirmadoConOtraClaveSeRechaza() {
        String token = new JwtService("otra-clave-distinta-de-mas-de-32-caracteres", 1).crearToken(usuario());
        assertTrue(new JwtService(SECRETO, 1).validar(token).isEmpty());
    }

    @Test
    void tokenVencidoSeRechaza() {
        JwtService jwt = new JwtService(SECRETO, -1);
        assertTrue(jwt.validar(jwt.crearToken(usuario())).isEmpty());
    }

    @Test
    void textoQueNoEsTokenSeRechaza() {
        assertTrue(new JwtService(SECRETO, 1).validar("esto-no-es-un-jwt").isEmpty());
    }

    @Test
    void secretoCortoHaceFallarElArranque() {
        JwtService jwt = new JwtService("corto", 1);
        assertThrows(IllegalStateException.class, jwt::validarSecreto);
    }
}
