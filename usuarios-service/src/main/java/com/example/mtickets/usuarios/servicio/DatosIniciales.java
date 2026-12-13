package com.example.mtickets.usuarios.servicio;

import com.example.mtickets.usuarios.dominio.Rol;
import com.example.mtickets.usuarios.dominio.Usuario;
import com.example.mtickets.usuarios.repositorio.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.seed", havingValue = "true")
public class DatosIniciales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);
    private static final String PASSWORD = "123456";
    private static final String CORREO_DIRECTOR = "direccion@mpaz.test";

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;

    public DatosIniciales(UsuarioRepository repo, PasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (repo.count() > 0) {
            if (!repo.existsByCorreoIgnoreCase(CORREO_DIRECTOR)) {
                crear("Elena Muñoz", "Directora", CORREO_DIRECTOR, Rol.DIRECTOR);
            }
            return;
        }
        crear("Carlos Rojas", "Encargado de Tecnología de la Información", "ti@mpaz.test", Rol.ADMINISTRADOR);
        crear("Luis Pérez", "Auxiliar de mantención", "luis@mpaz.test", Rol.RESPONSABLE);
        crear("Marta Soto", "Auxiliar de mantención", "marta@mpaz.test", Rol.RESPONSABLE);
        crear("Andrea Vidal", "Docente de Lenguaje", "andrea@mpaz.test", Rol.SOLICITANTE);
        crear("Jorge Núñez", "Docente de Matemática", "jorge@mpaz.test", Rol.SOLICITANTE);
        crear("Paula Araya", "Secretaria", "paula@mpaz.test", Rol.SOLICITANTE);
        crear("Elena Muñoz", "Directora", CORREO_DIRECTOR, Rol.DIRECTOR);
        log.warn("Se crearon usuarios de demostración con contraseña '{}'. Desactive app.seed en producción.", PASSWORD);
    }

    private void crear(String nombre, String cargo, String correo, Rol rol) {
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setCargo(cargo);
        u.setCorreo(correo);
        u.setPasswordHash(encoder.encode(PASSWORD));
        u.setRol(rol);
        u.setActivo(true);
        repo.save(u);
    }
}
