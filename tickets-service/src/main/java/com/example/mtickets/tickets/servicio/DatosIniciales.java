package com.example.mtickets.tickets.servicio;

import com.example.mtickets.tickets.dominio.Categoria;
import com.example.mtickets.tickets.dominio.Ubicacion;
import com.example.mtickets.tickets.repositorio.CategoriaRepository;
import com.example.mtickets.tickets.repositorio.UbicacionRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DatosIniciales implements CommandLineRunner {

    private final CategoriaRepository categorias;
    private final UbicacionRepository ubicaciones;

    public DatosIniciales(CategoriaRepository categorias, UbicacionRepository ubicaciones) {
        this.categorias = categorias;
        this.ubicaciones = ubicaciones;
    }

    @Override
    public void run(String... args) {
        if (categorias.count() == 0) {
            for (String nombre : List.of("Electricidad", "Plomería", "Computación e internet",
                    "Proyector y audiovisual", "Mobiliario", "Infraestructura", "Aseo", "Otro")) {
                Categoria c = new Categoria();
                c.setNombre(nombre);
                categorias.save(c);
            }
        }
        if (ubicaciones.count() == 0) {
            for (String nombre : List.of("Sala de clases", "Laboratorio de computación", "Biblioteca",
                    "Gimnasio", "Patio", "Baños", "Sala de profesores", "Oficinas administrativas", "Comedor")) {
                Ubicacion u = new Ubicacion();
                u.setNombre(nombre);
                ubicaciones.save(u);
            }
        }
    }
}
