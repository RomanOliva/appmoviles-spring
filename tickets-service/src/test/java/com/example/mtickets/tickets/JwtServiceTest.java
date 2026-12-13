package com.example.mtickets.tickets;

import com.example.mtickets.tickets.dominio.Rol;
import com.example.mtickets.tickets.seguridad.AuthUser;
import com.example.mtickets.tickets.seguridad.JwtService;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRETO = "una-clave-de-prueba-con-mas-de-32-caracteres";

    private String token(String secreto, long venceEnMs) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("2")
                .claim("rol", "RESPONSABLE")
                .claim("nombre", "Luis")
                .claim("cargo", "Auxiliar")
                .expirationTime(new Date(System.currentTimeMillis() + venceEnMs))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        jwt.sign(new MACSigner(secreto.getBytes(StandardCharsets.UTF_8)));
        return jwt.serialize();
    }

    @Test
    void leeUnTokenEmitidoConElMismoSecreto() throws Exception {
        AuthUser u = new JwtService(SECRETO).validar(token(SECRETO, 60_000)).orElseThrow();
        assertEquals(2L, u.id());
        assertEquals(Rol.RESPONSABLE, u.rol());
        assertEquals("Luis", u.nombre());
    }

    @Test
    void rechazaUnTokenConOtroSecreto() throws Exception {
        String ajeno = token("otra-clave-distinta-de-mas-de-32-caracteres", 60_000);
        assertTrue(new JwtService(SECRETO).validar(ajeno).isEmpty());
    }

    @Test
    void rechazaUnTokenVencido() throws Exception {
        assertTrue(new JwtService(SECRETO).validar(token(SECRETO, -1_000)).isEmpty());
    }

    @Test
    void rechazaTextoQueNoEsToken() {
        assertTrue(new JwtService(SECRETO).validar("esto-no-es-un-jwt").isEmpty());
    }
}
