package com.example.mtickets.usuarios;

import com.example.mtickets.usuarios.dominio.Rol;
import com.example.mtickets.usuarios.dominio.Usuario;
import com.example.mtickets.usuarios.dto.Dtos.ActualizarPerfilRequest;
import com.example.mtickets.usuarios.dto.Dtos.ActualizarUsuarioRequest;
import com.example.mtickets.usuarios.dto.Dtos.RecuperarRequest;
import com.example.mtickets.usuarios.dto.Dtos.RegistroRequest;
import com.example.mtickets.usuarios.dto.Dtos.RestablecerRequest;
import com.example.mtickets.usuarios.dto.Dtos.LoginRequest;
import com.example.mtickets.usuarios.error.ApiException;
import com.example.mtickets.usuarios.repositorio.UsuarioRepository;
import com.example.mtickets.usuarios.seguridad.AuthUser;
import com.example.mtickets.usuarios.seguridad.JwtService;
import com.example.mtickets.usuarios.servicio.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UsuarioServiceTest {

    @Mock UsuarioRepository repo;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private UsuarioService servicio;
    private Usuario admin;

    @BeforeEach
    void init() {
        servicio = new UsuarioService(repo, encoder,
                new JwtService("una-clave-de-prueba-con-mas-de-32-caracteres", 1));
        admin = new Usuario();
        admin.setId(1L);
        admin.setNombre("Carlos");
        admin.setCargo("TI");
        admin.setCorreo("ti@mpaz.test");
        admin.setPasswordHash(encoder.encode("123456"));
        admin.setRol(Rol.ADMINISTRADOR);
        admin.setActivo(true);
        when(repo.findByCorreoIgnoreCase("ti@mpaz.test")).thenReturn(Optional.of(admin));
        when(repo.findById(1L)).thenReturn(Optional.of(admin));
    }

    @Test
    void registro_crea_usuario_con_rol_solicitante() {
        when(repo.existsByCorreoIgnoreCase("nuevo@mpaz.test")).thenReturn(false);
        when(repo.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        var u = servicio.registrar(new RegistroRequest("Nuevo", "Docente", "Nuevo@mpaz.test", "123456"));
        assertEquals(Rol.SOLICITANTE, u.rol());
        assertEquals("nuevo@mpaz.test", u.correo());
    }

    @Test
    void registro_con_correo_repetido_da_409() {
        when(repo.existsByCorreoIgnoreCase("ti@mpaz.test")).thenReturn(true);
        ApiException e = assertThrows(ApiException.class,
                () -> servicio.registrar(new RegistroRequest("Otro", "Docente", "ti@mpaz.test", "123456")));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
    }

    @Test
    void actualizar_perfil_cambia_nombre_y_cargo() {
        when(repo.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        AuthUser actor = new AuthUser(1L, Rol.ADMINISTRADOR, "Carlos", "TI", "t");
        var u = servicio.actualizarPerfil(actor, new ActualizarPerfilRequest("Carlos R.", "Jefe de TI"));
        assertEquals("Carlos R.", u.nombre());
        assertEquals("Jefe de TI", u.cargo());
    }

    @Test
    void recuperar_y_restablecer_cambia_la_clave() {
        when(repo.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        ReflectionTestUtils.setField(servicio, "mostrarCodigo", true);
        var respuesta = servicio.recuperar(new RecuperarRequest("ti@mpaz.test"));
        assertNotNull(respuesta.codigo());
        servicio.restablecer(new RestablecerRequest("ti@mpaz.test", respuesta.codigo(), "nueva123"));
        assertTrue(encoder.matches("nueva123", admin.getPasswordHash()));
        assertNull(admin.getCodigoRecuperacion());
    }

    @Test
    void recuperar_con_correo_desconocido_no_revela_nada() {
        ReflectionTestUtils.setField(servicio, "mostrarCodigo", true);
        var respuesta = servicio.recuperar(new RecuperarRequest("nadie@mpaz.test"));
        assertNull(respuesta.codigo());
        assertNotNull(respuesta.mensaje());
    }

    @Test
    void restablecer_con_codigo_incorrecto_da_400_y_cuenta_el_intento() {
        when(repo.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        ReflectionTestUtils.setField(servicio, "mostrarCodigo", true);
        servicio.recuperar(new RecuperarRequest("ti@mpaz.test"));
        ApiException e = assertThrows(ApiException.class,
                () -> servicio.restablecer(new RestablecerRequest("ti@mpaz.test", "000000", "nueva123")));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        assertEquals(1, admin.getIntentosRecuperacion());
    }

    @Test
    void restablecer_con_codigo_vencido_da_400() {
        when(repo.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        admin.setCodigoRecuperacion(encoder.encode("123456"));
        admin.setCodigoExpira(Instant.now().minusSeconds(60));
        ApiException e = assertThrows(ApiException.class,
                () -> servicio.restablecer(new RestablecerRequest("ti@mpaz.test", "123456", "nueva123")));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }

    @Test
    void restablecer_se_bloquea_tras_demasiados_intentos() {
        when(repo.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        admin.setCodigoRecuperacion(encoder.encode("123456"));
        admin.setCodigoExpira(Instant.now().plusSeconds(600));
        admin.setIntentosRecuperacion(5);
        ApiException e = assertThrows(ApiException.class,
                () -> servicio.restablecer(new RestablecerRequest("ti@mpaz.test", "123456", "nueva123")));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        assertNull(admin.getCodigoRecuperacion());
    }

    @Test
    void login_correcto_devuelve_token() {
        var r = servicio.login(new LoginRequest("ti@mpaz.test", "123456"));
        assertNotNull(r.token());
        assertEquals("ti@mpaz.test", r.usuario().correo());
    }

    @Test
    void login_con_clave_incorrecta_da_401() {
        ApiException e = assertThrows(ApiException.class,
                () -> servicio.login(new LoginRequest("ti@mpaz.test", "equivocada")));
        assertEquals(HttpStatus.UNAUTHORIZED, e.getStatus());
    }

    @Test
    void login_de_usuario_inactivo_da_401() {
        admin.setActivo(false);
        ApiException e = assertThrows(ApiException.class,
                () -> servicio.login(new LoginRequest("ti@mpaz.test", "123456")));
        assertEquals(HttpStatus.UNAUTHORIZED, e.getStatus());
    }

    @Test
    void administrador_no_puede_desactivarse_a_si_mismo() {
        AuthUser actor = new AuthUser(1L, Rol.ADMINISTRADOR, "Carlos", "TI", "t");
        var req = new ActualizarUsuarioRequest("Carlos", "TI", Rol.ADMINISTRADOR, false, null);
        ApiException e = assertThrows(ApiException.class, () -> servicio.actualizar(actor, 1L, req));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
    }
}
