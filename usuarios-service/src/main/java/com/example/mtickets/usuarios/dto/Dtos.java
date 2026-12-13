package com.example.mtickets.usuarios.dto;

import com.example.mtickets.usuarios.dominio.Rol;
import com.example.mtickets.usuarios.dominio.Usuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class Dtos {

    private Dtos() {
    }

    public record LoginRequest(@NotBlank String correo, @NotBlank String password) {
    }

    public record CrearUsuarioRequest(
            @NotBlank @Size(max = 120) String nombre,
            @NotBlank @Size(max = 120) String cargo,
            @NotBlank @Email @Size(max = 160) String correo,
            @NotBlank @Size(min = 6, max = 100) String password,
            @NotNull Rol rol) {
    }

    public record ActualizarUsuarioRequest(
            @NotBlank @Size(max = 120) String nombre,
            @NotBlank @Size(max = 120) String cargo,
            @NotNull Rol rol,
            @NotNull Boolean activo,
            @Size(min = 6, max = 100) String nuevaPassword) {
    }

    public record RegistroRequest(
            @NotBlank @Size(max = 120) String nombre,
            @NotBlank @Size(max = 120) String cargo,
            @NotBlank @Email @Size(max = 160) String correo,
            @NotBlank @Size(min = 6, max = 100) String password) {
    }

    public record ActualizarPerfilRequest(
            @NotBlank @Size(max = 120) String nombre,
            @NotBlank @Size(max = 120) String cargo) {
    }

    public record RecuperarRequest(@NotBlank @Email String correo) {
    }

    public record RecuperarResponse(String mensaje, String codigo) {
    }

    public record RestablecerRequest(
            @NotBlank @Email String correo,
            @NotBlank @Pattern(regexp = "\\d{6}", message = "debe tener 6 dígitos") String codigo,
            @NotBlank @Size(min = 6, max = 100) String nueva) {
    }

    public record CambiarPasswordRequest(
            @NotBlank String actual,
            @NotBlank @Size(min = 6, max = 100) String nueva) {
    }

    public record UsuarioDTO(Long id, String nombre, String cargo, String correo, Rol rol, boolean activo) {
        public static UsuarioDTO de(Usuario u) {
            return new UsuarioDTO(u.getId(), u.getNombre(), u.getCargo(), u.getCorreo(), u.getRol(), u.isActivo());
        }
    }

    public record UsuarioResumen(Long id, String nombre, String cargo, Rol rol, boolean activo) {
        public static UsuarioResumen de(Usuario u) {
            return new UsuarioResumen(u.getId(), u.getNombre(), u.getCargo(), u.getRol(), u.isActivo());
        }
    }

    public record LoginResponse(String token, String tipo, UsuarioDTO usuario) {
    }
}
