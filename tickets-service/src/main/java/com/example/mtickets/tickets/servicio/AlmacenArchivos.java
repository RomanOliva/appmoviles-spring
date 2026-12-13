package com.example.mtickets.tickets.servicio;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Component
public class AlmacenArchivos {

    private final Path raiz;

    public AlmacenArchivos(@Value("${app.storage-dir}") String directorio) {
        this.raiz = Path.of(directorio).toAbsolutePath().normalize();
        try {
            Files.createDirectories(raiz);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo crear el directorio de archivos", e);
        }
    }

    public String guardar(MultipartFile archivo, String extension) throws IOException {
        String nombre = UUID.randomUUID() + "." + extension;
        try (InputStream in = archivo.getInputStream()) {
            Files.copy(in, raiz.resolve(nombre), StandardCopyOption.REPLACE_EXISTING);
        }
        return nombre;
    }

    public Resource cargar(String nombre) {
        return new FileSystemResource(raiz.resolve(nombre));
    }

    public void eliminar(String nombre) {
        try {
            Path destino = raiz.resolve(nombre).normalize();
            if (destino.startsWith(raiz)) {
                Files.deleteIfExists(destino);
            }
        } catch (IOException ignorado) {
        }
    }
}
