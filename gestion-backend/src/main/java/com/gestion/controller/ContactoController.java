package com.gestion.controller;

import com.gestion.dto.request.ContactoRequest;
import com.gestion.dto.response.ContactoResponse;
import com.gestion.dto.response.PaginaResponse;
import com.gestion.service.ContactoService;
import com.gestion.storage.FotoArchivo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Duration;

/**
 * Solo traduce HTTP ↔ service: recibe, delega y responde. Las reglas de negocio viven en ContactoServiceImpl.
 * Crear y editar usan multipart/form-data con dos partes: "datos" (JSON de ContactoRequest) y "foto" (archivo).
 */
@RestController
@RequestMapping("/api/contactos")
@RequiredArgsConstructor
public class ContactoController {

    private final ContactoService contactoService;

    @GetMapping
    public PaginaResponse<ContactoResponse> listar(
            @RequestParam(name = "busqueda", required = false)
            @Size(max = 100, message = "La búsqueda no debe superar los 100 caracteres") String textoBusqueda,
            @RequestParam(name = "page", defaultValue = "0")
            @Min(value = 0, message = "La página no puede ser negativa") int numeroPagina,
            @RequestParam(name = "size", defaultValue = "10")
            @Min(value = 1, message = "El tamaño de página mínimo es 1")
            @Max(value = 50, message = "El tamaño de página máximo es 50") int tamanioPagina) {
        return contactoService.listar(textoBusqueda, numeroPagina, tamanioPagina);
    }

    @GetMapping("/{idContacto}")
    public ContactoResponse obtener(@PathVariable Long idContacto) {
        return contactoService.obtener(idContacto);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ContactoResponse> crear(
            @Valid @RequestPart("datos") ContactoRequest datos,
            @RequestPart(name = "foto", required = false) MultipartFile foto) {
        ContactoResponse contactoCreado = contactoService.crear(datos, foto);
        // Relativa a propósito: la dirección pública (host, puerto, https) la conoce nginx, no el backend.
        URI ubicacion = UriComponentsBuilder.fromPath("/api/contactos/{idContacto}")
                .buildAndExpand(contactoCreado.idContacto())
                .toUri();
        return ResponseEntity.created(ubicacion).body(contactoCreado);
    }

    @PutMapping(path = "/{idContacto}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ContactoResponse actualizar(
            @PathVariable Long idContacto,
            @Valid @RequestPart("datos") ContactoRequest datos,
            @RequestPart(name = "foto", required = false) MultipartFile foto) {
        return contactoService.actualizar(idContacto, datos, foto);
    }

    /** Solo ADMINISTRADOR (regla en SecurityConfig). */
    @DeleteMapping("/{idContacto}")
    public ResponseEntity<Void> eliminar(@PathVariable Long idContacto) {
        contactoService.eliminar(idContacto);
        return ResponseEntity.noContent().build();
    }

    /** La foto solo se entrega a usuarios con sesión; private impide que la guarden cachés compartidas. */
    @GetMapping("/{idContacto}/foto")
    public ResponseEntity<Resource> obtenerFoto(@PathVariable Long idContacto) {
        FotoArchivo foto = contactoService.obtenerFoto(idContacto);
        return ResponseEntity.ok()
                .contentType(foto.tipoContenido())
                .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePrivate())
                .body(foto.contenido());
    }
}
