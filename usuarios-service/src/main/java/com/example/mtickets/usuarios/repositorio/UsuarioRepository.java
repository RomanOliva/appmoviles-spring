package com.example.mtickets.usuarios.repositorio;

import com.example.mtickets.usuarios.dominio.Rol;
import com.example.mtickets.usuarios.dominio.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    List<Usuario> findAllByOrderByNombre();

    List<Usuario> findByRolOrderByNombre(Rol rol);

    List<Usuario> findByActivoTrueAndRolInOrderByNombre(Collection<Rol> roles);
}
