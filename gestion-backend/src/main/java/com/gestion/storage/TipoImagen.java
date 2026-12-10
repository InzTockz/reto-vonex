package com.gestion.storage;

import org.springframework.http.MediaType;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Formatos de foto aceptados, reconocidos por su firma ("magic bytes"): los primeros bytes del archivo.
 * La extensión y el Content-Type los decide quien sube el archivo y se pueden falsificar; la firma no.
 * Para aceptar un formato nuevo basta con agregar una constante (principio abierto/cerrado).
 */
public enum TipoImagen {

    JPEG("jpg", MediaType.IMAGE_JPEG,
            contenido -> tieneBytes(contenido, 0, 0xFF, 0xD8, 0xFF)),
    PNG("png", MediaType.IMAGE_PNG,
            contenido -> tieneBytes(contenido, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)),
    WEBP("webp", MediaType.parseMediaType("image/webp"),
            contenido -> tieneBytes(contenido, 0, 'R', 'I', 'F', 'F') && tieneBytes(contenido, 8, 'W', 'E', 'B', 'P'));

    private final String extension;
    private final MediaType tipoContenido;
    private final Predicate<byte[]> firma;

    TipoImagen(String extension, MediaType tipoContenido, Predicate<byte[]> firma) {
        this.extension = extension;
        this.tipoContenido = tipoContenido;
        this.firma = firma;
    }

    public String getExtension() {
        return extension;
    }

    public MediaType getTipoContenido() {
        return tipoContenido;
    }

    public static Optional<TipoImagen> detectar(byte[] contenido) {
        return Arrays.stream(values()).filter(tipo -> tipo.firma.test(contenido)).findFirst();
    }

    public static Optional<TipoImagen> desdeExtension(String extension) {
        return Arrays.stream(values()).filter(tipo -> tipo.extension.equals(extension)).findFirst();
    }

    private static boolean tieneBytes(byte[] contenido, int desde, int... esperados) {
        if (contenido.length < desde + esperados.length) {
            return false;
        }
        for (int posicion = 0; posicion < esperados.length; posicion++) {
            if ((contenido[desde + posicion] & 0xFF) != esperados[posicion]) {
                return false;
            }
        }
        return true;
    }
}
