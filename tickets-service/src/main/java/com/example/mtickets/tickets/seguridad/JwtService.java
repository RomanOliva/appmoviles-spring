package com.example.mtickets.tickets.seguridad;

import com.example.mtickets.tickets.dominio.Rol;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.Date;
import java.util.Optional;

@Service
public class JwtService {

    private static final int LARGO_MINIMO_SECRETO = 32;

    private final byte[] secreto;

    public JwtService(@Value("${app.jwt.secret}") String secreto) {
        this.secreto = secreto.getBytes(StandardCharsets.UTF_8);
    }

    @PostConstruct
    void validarSecreto() {
        if (secreto.length < LARGO_MINIMO_SECRETO) {
            throw new IllegalStateException(
                    "JWT_SECRET debe tener al menos " + LARGO_MINIMO_SECRETO + " caracteres");
        }
    }

    public Optional<AuthUser> validar(String token) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!jwt.verify(new MACVerifier(secreto))) {
                return Optional.empty();
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            Date vence = claims.getExpirationTime();
            if (vence == null || vence.before(new Date())) {
                return Optional.empty();
            }
            return Optional.of(new AuthUser(
                    Long.valueOf(claims.getSubject()),
                    Rol.valueOf(claims.getStringClaim("rol")),
                    claims.getStringClaim("nombre"),
                    claims.getStringClaim("cargo"),
                    token));
        } catch (ParseException | JOSEException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
