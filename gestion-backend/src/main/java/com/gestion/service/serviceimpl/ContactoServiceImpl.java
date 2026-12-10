package com.gestion.service.serviceimpl;

import com.gestion.dto.request.ContactoRequest;
import com.gestion.dto.response.ContactoResponse;
import com.gestion.dto.response.PaginaResponse;
import com.gestion.entity.ContactoEntity;
import com.gestion.exception.ConflictoException;
import com.gestion.exception.RecursoNoEncontradoException;
import com.gestion.exception.ReglaNegocioException;
import com.gestion.mapper.ContactoMapper;
import com.gestion.repository.ContactoRepository;
import com.gestion.service.ContactoService;
import com.gestion.storage.FotoArchivo;
import com.gestion.storage.FotoStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ContactoServiceImpl implements ContactoService {

    private static final Sort ORDEN_ALFABETICO = Sort.by("apellidos", "nombres");

    private final ContactoRepository contactoRepository;
    private final ContactoMapper contactoMapper;
    private final FotoStorageService fotoStorageService;

    @Override
    @Transactional(readOnly = true)
    public PaginaResponse<ContactoResponse> listar(String textoBusqueda, int numeroPagina, int tamanioPagina) {
        String textoNormalizado = StringUtils.hasText(textoBusqueda) ? textoBusqueda.trim() : null;
        PageRequest paginacion = PageRequest.of(numeroPagina, tamanioPagina, ORDEN_ALFABETICO);
        return PaginaResponse.desde(
                contactoRepository.buscarPorTexto(textoNormalizado, paginacion).map(contactoMapper::aResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public ContactoResponse obtener(Long idContacto) {
        return contactoMapper.aResponse(buscarContacto(idContacto));
    }

    @Override
    @Transactional
    public ContactoResponse crear(ContactoRequest datos, MultipartFile foto) {
        if (foto == null || foto.isEmpty()) {
            throw new ReglaNegocioException("La foto es obligatoria");
        }
        ContactoRequest datosNormalizados = normalizar(datos);
        if (contactoRepository.existsByDni(datosNormalizados.dni())) {
            throw new ConflictoException("Ya existe un contacto con el DNI " + datosNormalizados.dni());
        }

        ContactoEntity contacto = new ContactoEntity();
        aplicarDatos(datosNormalizados, contacto);
        contacto.setFoto(guardarFoto(foto, null));
        // saveAndFlush: si la base de datos rechaza algo (p. ej. UNIQUE del DNI), falla aquí y no al confirmar.
        return contactoMapper.aResponse(contactoRepository.saveAndFlush(contacto));
    }

    @Override
    @Transactional
    public ContactoResponse actualizar(Long idContacto, ContactoRequest datos, MultipartFile foto) {
        ContactoEntity contacto = buscarContacto(idContacto);
        ContactoRequest datosNormalizados = normalizar(datos);
        if (contactoRepository.existsByDniAndIdContactoNot(datosNormalizados.dni(), idContacto)) {
            throw new ConflictoException("Ya existe otro contacto con el DNI " + datosNormalizados.dni());
        }

        aplicarDatos(datosNormalizados, contacto);
        if (foto != null && !foto.isEmpty()) {
            contacto.setFoto(guardarFoto(foto, contacto.getFoto()));
        }
        contactoRepository.flush();
        return contactoMapper.aResponse(contacto);
    }

    @Override
    @Transactional
    public void eliminar(Long idContacto) {
        ContactoEntity contacto = buscarContacto(idContacto);
        String foto = contacto.getFoto();
        contactoRepository.delete(contacto);
        contactoRepository.flush();
        alConfirmarse(() -> {
            if (foto != null) {
                fotoStorageService.eliminar(foto);
            }
        });
    }

    @Override
    @Transactional(readOnly = true)
    public FotoArchivo obtenerFoto(Long idContacto) {
        ContactoEntity contacto = buscarContacto(idContacto);
        if (contacto.getFoto() == null) {
            throw new RecursoNoEncontradoException("El contacto no tiene foto");
        }
        return fotoStorageService.cargar(contacto.getFoto());
    }

    private ContactoEntity buscarContacto(Long idContacto) {
        return contactoRepository.findById(idContacto)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el contacto " + idContacto));
    }

    /** Datos simples con el mapper; teléfonos y correos con los métodos de la entidad que mantienen la relación. */
    private void aplicarDatos(ContactoRequest datos, ContactoEntity contacto) {
        contactoMapper.actualizarEntidad(datos, contacto);
        contacto.reemplazarTelefonos(datos.telefonos());
        contacto.reemplazarCorreos(datos.correos());
    }

    /**
     * Guarda la foto nueva y coordina los archivos con el resultado de la transacción:
     * - si se confirma: se borra la foto anterior (ya nadie la usa);
     * - si se revierte: se borra la foto nueva (quedaría huérfana en el disco).
     * La base de datos se revierte sola; el disco no, por eso se hace a mano.
     */
    private String guardarFoto(MultipartFile fotoNueva, String fotoAnterior) {
        String nombreFotoNueva = fotoStorageService.guardar(fotoNueva);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int estado) {
                if (estado == STATUS_COMMITTED) {
                    if (fotoAnterior != null) {
                        fotoStorageService.eliminar(fotoAnterior);
                    }
                } else {
                    fotoStorageService.eliminar(nombreFotoNueva);
                }
            }
        });
        return nombreFotoNueva;
    }

    private static void alConfirmarse(Runnable accion) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                accion.run();
            }
        });
    }

    /** Limpia los datos antes de aplicar las reglas: espacios sobrantes y correos en minúsculas. */
    private static ContactoRequest normalizar(ContactoRequest datos) {
        List<String> telefonos = datos.telefonos().stream().map(String::trim).toList();
        List<String> correos = datos.correos().stream()
                .map(correo -> correo.trim().toLowerCase(Locale.ROOT))
                .toList();
        validarSinRepetidos(telefonos, "teléfono");
        validarSinRepetidos(correos, "correo");

        return new ContactoRequest(
                normalizarEspacios(datos.nombres()),
                normalizarEspacios(datos.apellidos()),
                datos.dni().trim(),
                datos.tipo(),
                telefonos,
                correos);
    }

    private static void validarSinRepetidos(List<String> valores, String descripcion) {
        Set<String> vistos = new HashSet<>();
        for (String valor : valores) {
            if (!vistos.add(valor)) {
                throw new ReglaNegocioException("El " + descripcion + " " + valor + " está repetido");
            }
        }
    }

    /** "  Ana    María " → "Ana María" */
    private static String normalizarEspacios(String texto) {
        return texto.trim().replaceAll("\\s+", " ");
    }
}
