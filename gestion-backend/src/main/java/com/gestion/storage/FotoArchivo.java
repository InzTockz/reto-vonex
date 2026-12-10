package com.gestion.storage;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;

/** Una foto lista para enviarse: su contenido y su tipo (image/jpeg, image/png o image/webp). */
public record FotoArchivo(Resource contenido, MediaType tipoContenido) {
}
