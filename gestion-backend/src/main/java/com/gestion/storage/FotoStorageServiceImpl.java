package com.gestion.storage;

import com.gestion.exception.RecursoNoEncontradoException;
import com.gestion.exception.ReglaNegocioException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import java.util.regex.Pattern;

/** Guarda las fotos en una carpeta del servidor (en Docker, un volumen), fuera de cualquier ruta pública. */
@Slf4j
@Service
public class FotoStorageServiceImpl implements FotoStorageService {

    static final long TAMANIO_MAXIMO_BYTES = 2L * 1024 * 1024; // 2 MB

    /** Solo nombres generados por este servicio: UUID + extensión permitida. Bloquea rutas como "../../etc/passwd". */
    private static final Pattern NOMBRE_ARCHIVO_VALIDO =
            Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(jpg|png|webp)$");

    private final Path directorioFotos;

    public FotoStorageServiceImpl(@Value("${app.fotos.directorio}") String directorio) throws IOException {
        this.directorioFotos = Path.of(directorio).toAbsolutePath().normalize();
        Files.createDirectories(this.directorioFotos);
    }

    @Override
    public String guardar(MultipartFile foto) {
        if (foto == null || foto.isEmpty()) {
            throw new ReglaNegocioException("La foto está vacía");
        }
        // Spring ya limita el tamaño de la petición; se valida de nuevo aquí para no depender de la configuración.
        if (foto.getSize() > TAMANIO_MAXIMO_BYTES) {
            throw new ReglaNegocioException("La foto no debe superar los 2 MB");
        }

        byte[] contenido = leerContenido(foto);
        TipoImagen tipo = TipoImagen.detectar(contenido)
                .orElseThrow(() -> new ReglaNegocioException("Formato de foto no permitido: solo JPG, PNG o WebP"));

        // Nunca se usa el nombre original del archivo: puede traer rutas o caracteres peligrosos.
        String nombreArchivo = UUID.randomUUID() + "." + tipo.getExtension();
        try {
            Files.write(directorioFotos.resolve(nombreArchivo), contenido, StandardOpenOption.CREATE_NEW);
        } catch (IOException error) {
            throw new UncheckedIOException("No se pudo guardar la foto", error);
        }
        return nombreArchivo;
    }

    @Override
    public FotoArchivo cargar(String nombreArchivo) {
        Path ruta = resolverRutaSegura(nombreArchivo);
        if (!Files.isRegularFile(ruta)) {
            throw new RecursoNoEncontradoException("La foto no existe");
        }
        String extension = nombreArchivo.substring(nombreArchivo.lastIndexOf('.') + 1);
        TipoImagen tipo = TipoImagen.desdeExtension(extension)
                .orElseThrow(() -> new RecursoNoEncontradoException("La foto no existe"));
        return new FotoArchivo(new FileSystemResource(ruta), tipo.getTipoContenido());
    }

    @Override
    public void eliminar(String nombreArchivo) {
        try {
            Files.deleteIfExists(resolverRutaSegura(nombreArchivo));
        } catch (IOException | IllegalArgumentException error) {
            log.warn("No se pudo borrar la foto {}: {}", nombreArchivo, error.getMessage());
        }
    }

    private Path resolverRutaSegura(String nombreArchivo) {
        if (nombreArchivo == null || !NOMBRE_ARCHIVO_VALIDO.matcher(nombreArchivo).matches()) {
            throw new IllegalArgumentException("Nombre de archivo de foto inválido");
        }
        Path ruta = directorioFotos.resolve(nombreArchivo).normalize();
        if (!ruta.startsWith(directorioFotos)) { // defensa adicional contra salir de la carpeta
            throw new IllegalArgumentException("Nombre de archivo de foto inválido");
        }
        return ruta;
    }

    private static byte[] leerContenido(MultipartFile foto) {
        try {
            return foto.getBytes();
        } catch (IOException error) {
            throw new UncheckedIOException("No se pudo leer la foto", error);
        }
    }
}
