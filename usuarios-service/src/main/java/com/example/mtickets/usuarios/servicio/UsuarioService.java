package com.example.mtickets.usuarios.servicio;

import com.example.mtickets.usuarios.dominio.Rol;
import com.example.mtickets.usuarios.dominio.Usuario;
import com.example.mtickets.usuarios.dto.Dtos.*;
import com.example.mtickets.usuarios.error.ApiException;
import com.example.mtickets.usuarios.repositorio.UsuarioRepository;
import com.example.mtickets.usuarios.seguridad.AuthUser;
import com.example.mtickets.usuarios.seguridad.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class UsuarioService {

    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final long MINUTOS_VIGENCIA_CODIGO = 15;
    private static final int MAX_INTENTOS_CODIGO = 5;

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    @Value("${app.recuperacion.mostrar-codigo:false}")
    private boolean mostrarCodigo;

    public UsuarioService(UsuarioRepository repo, PasswordEncoder encoder, JwtService jwt) {
        this.repo = repo;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public LoginResponse login(LoginRequest r) {
        Usuario u = repo.findByCorreoIgnoreCase(r.correo().trim()).orElse(null);
        if (u == null || !u.isActivo() || !encoder.matches(r.password(), u.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");
        }
        return new LoginResponse(jwt.crearToken(u), "Bearer", UsuarioDTO.de(u));
    }

    @Transactional(readOnly = true)
    public UsuarioDTO yo(AuthUser actor) {
        return UsuarioDTO.de(buscar(actor.id()));
    }

    @Transactional(readOnly = true)
    public List<UsuarioDTO> listar(Rol rol) {
        List<Usuario> usuarios = rol == null ? repo.findAllByOrderByNombre() : repo.findByRolOrderByNombre(rol);
        return usuarios.stream().map(UsuarioDTO::de).toList();
    }

    @Transactional(readOnly = true)
    public List<UsuarioResumen> responsables() {
        return repo.findByActivoTrueAndRolInOrderByNombre(List.of(Rol.ADMINISTRADOR, Rol.RESPONSABLE))
                .stream().map(UsuarioResumen::de).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResumen resumen(Long id) {
        return UsuarioResumen.de(buscar(id));
    }

    @Transactional
    public UsuarioDTO crear(CrearUsuarioRequest r) {
        String correo = r.correo().trim().toLowerCase();
        if (repo.existsByCorreoIgnoreCase(correo)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe un usuario con ese correo");
        }
        Usuario u = new Usuario();
        u.setNombre(r.nombre().trim());
        u.setCargo(r.cargo().trim());
        u.setCorreo(correo);
        u.setPasswordHash(encoder.encode(r.password()));
        u.setRol(r.rol());
        u.setActivo(true);
        return UsuarioDTO.de(repo.save(u));
    }

    @Transactional
    public UsuarioDTO actualizar(AuthUser actor, Long id, ActualizarUsuarioRequest r) {
        Usuario u = buscar(id);
        if (u.getId().equals(actor.id()) && (!r.activo() || r.rol() != Rol.ADMINISTRADOR)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "No puede desactivarse ni quitarse el rol de administrador a sí mismo");
        }
        u.setNombre(r.nombre().trim());
        u.setCargo(r.cargo().trim());
        u.setRol(r.rol());
        u.setActivo(r.activo());
        if (r.nuevaPassword() != null && !r.nuevaPassword().isBlank()) {
            u.setPasswordHash(encoder.encode(r.nuevaPassword()));
        }
        return UsuarioDTO.de(repo.save(u));
    }

    @Transactional
    public UsuarioDTO registrar(RegistroRequest r) {
        return crear(new CrearUsuarioRequest(r.nombre(), r.cargo(), r.correo(), r.password(), Rol.SOLICITANTE));
    }

    @Transactional
    public UsuarioDTO actualizarPerfil(AuthUser actor, ActualizarPerfilRequest r) {
        Usuario u = buscar(actor.id());
        u.setNombre(r.nombre().trim());
        u.setCargo(r.cargo().trim());
        return UsuarioDTO.de(repo.save(u));
    }

    @Transactional
    public RecuperarResponse recuperar(RecuperarRequest r) {
        String mensaje = "Si el correo está registrado, se generó un código de recuperación válido por "
                + MINUTOS_VIGENCIA_CODIGO + " minutos";
        Usuario u = repo.findByCorreoIgnoreCase(r.correo().trim()).orElse(null);
        if (u == null || !u.isActivo()) {
            return new RecuperarResponse(mensaje, null);
        }
        String codigo = String.format("%06d", ALEATORIO.nextInt(1_000_000));
        u.setCodigoRecuperacion(encoder.encode(codigo));
        u.setCodigoExpira(Instant.now().plus(MINUTOS_VIGENCIA_CODIGO, ChronoUnit.MINUTES));
        u.setIntentosRecuperacion(0);
        repo.save(u);
        return new RecuperarResponse(mensaje, mostrarCodigo ? codigo : null);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public void restablecer(RestablecerRequest r) {
        Usuario u = repo.findByCorreoIgnoreCase(r.correo().trim()).orElse(null);
        if (u == null || u.getCodigoRecuperacion() == null || u.getCodigoExpira() == null
                || u.getCodigoExpira().isBefore(Instant.now())) {
            throw codigoInvalido();
        }
        int intentos = u.getIntentosRecuperacion() == null ? 0 : u.getIntentosRecuperacion();
        if (intentos >= MAX_INTENTOS_CODIGO) {
            limpiarCodigo(u);
            repo.save(u);
            throw codigoInvalido();
        }
        if (!encoder.matches(r.codigo(), u.getCodigoRecuperacion())) {
            u.setIntentosRecuperacion(intentos + 1);
            repo.save(u);
            throw codigoInvalido();
        }
        u.setPasswordHash(encoder.encode(r.nueva()));
        limpiarCodigo(u);
        repo.save(u);
    }

    private ApiException codigoInvalido() {
        return new ApiException(HttpStatus.BAD_REQUEST, "El código no es válido o venció");
    }

    private void limpiarCodigo(Usuario u) {
        u.setCodigoRecuperacion(null);
        u.setCodigoExpira(null);
        u.setIntentosRecuperacion(null);
    }

    @Transactional
    public void cambiarPassword(AuthUser actor, CambiarPasswordRequest r) {
        Usuario u = buscar(actor.id());
        if (!encoder.matches(r.actual(), u.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La contraseña actual no es correcta");
        }
        u.setPasswordHash(encoder.encode(r.nueva()));
        repo.save(u);
    }

    private Usuario buscar(Long id) {
        return repo.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "El usuario no existe"));
    }
}
