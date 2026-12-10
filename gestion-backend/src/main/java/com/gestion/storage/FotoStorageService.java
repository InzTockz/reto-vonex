package com.gestion.storage;

import org.springframework.web.multipart.MultipartFile;

/** Guarda, entrega y borra las fotos de los contactos. No sabe nada de contactos ni de la base de datos. */
public interface FotoStorageService {

    /** Valida tipo y tamaño, guarda el archivo con un nombre generado y devuelve ese nombre. */
    String guardar(MultipartFile foto);

    FotoArchivo cargar(String nombreArchivo);

    /** Borra el archivo si existe. Un fallo se registra en el log pero no interrumpe la operación. */
    void eliminar(String nombreArchivo);
}
