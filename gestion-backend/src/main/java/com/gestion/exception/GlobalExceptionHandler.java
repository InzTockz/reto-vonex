package com.gestion.exception;

import com.gestion.dto.response.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Convierte cualquier error en un ErrorResponse JSON, sin exponer detalles internos (stack traces, SQL).
 * Extiende ResponseEntityExceptionHandler para cubrir también los errores estándar de Spring MVC
 * (404 de ruta, 405, 413, 415, JSON mal formado...).
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String MENSAJE_DATOS_INVALIDOS = "Hay datos inválidos";

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> manejarNoEncontrado(RecursoNoEncontradoException error) {
        return responder(HttpStatus.NOT_FOUND, error.getMessage());
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<ErrorResponse> manejarReglaNegocio(ReglaNegocioException error) {
        return responder(HttpStatus.BAD_REQUEST, error.getMessage());
    }

    @ExceptionHandler(ConflictoException.class)
    public ResponseEntity<ErrorResponse> manejarConflicto(ConflictoException error) {
        return responder(HttpStatus.CONFLICT, error.getMessage());
    }

    /** Última barrera: la restricción UNIQUE de la base de datos (p. ej. dos altas simultáneas con el mismo DNI). */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> manejarIntegridad(DataIntegrityViolationException error) {
        log.warn("Violación de integridad de datos: {}", error.getMostSpecificCause().getMessage());
        return responder(HttpStatus.CONFLICT, "Los datos entran en conflicto con un registro existente");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> manejarInesperado(Exception error) {
        log.error("Error no controlado", error);
        return responder(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error inesperado");
    }

    /** @Valid sobre el cuerpo (ContactoRequest): un mensaje por campo inválido. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException error, HttpHeaders cabeceras, HttpStatusCode estado, WebRequest peticion) {
        Map<String, String> errores = new LinkedHashMap<>();
        error.getBindingResult().getFieldErrors()
                .forEach(campo -> errores.putIfAbsent(campo.getField(), campo.getDefaultMessage()));
        return ResponseEntity.badRequest()
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), MENSAJE_DATOS_INVALIDOS, errores));
    }

    /** Restricciones sobre parámetros sueltos (p. ej. @Max(50) en el tamaño de página). */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException error, HttpHeaders cabeceras, HttpStatusCode estado, WebRequest peticion) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (ParameterValidationResult resultado : error.getParameterValidationResults()) {
            String nombreParametro = nombreParametroHttp(resultado);
            resultado.getResolvableErrors().stream()
                    .map(MessageSourceResolvable::getDefaultMessage)
                    .findFirst()
                    .ifPresent(mensaje -> errores.put(nombreParametro, mensaje));
        }
        return ResponseEntity.badRequest()
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), MENSAJE_DATOS_INVALIDOS, errores));
    }

    /** Resto de errores estándar de Spring MVC: mismo formato JSON, mensaje genérico según el código. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception error, Object cuerpo, HttpHeaders cabeceras, HttpStatusCode estado, WebRequest peticion) {
        return ResponseEntity.status(estado)
                .headers(cabeceras)
                .body(new ErrorResponse(estado.value(), mensajeGenerico(estado)));
    }

    private static String nombreParametroHttp(ParameterValidationResult resultado) {
        RequestParam parametro = resultado.getMethodParameter().getParameterAnnotation(RequestParam.class);
        if (parametro != null && !parametro.name().isBlank()) {
            return parametro.name();
        }
        return resultado.getMethodParameter().getParameterName();
    }

    private static String mensajeGenerico(HttpStatusCode estado) {
        return switch (estado.value()) {
            case 400 -> "Solicitud inválida: revise el formato de los datos enviados";
            case 404 -> "Recurso no encontrado";
            case 405 -> "Método HTTP no permitido";
            case 413 -> "La foto supera el tamaño máximo permitido (2 MB)";
            case 415 -> "Tipo de contenido no soportado";
            default -> "No se pudo procesar la solicitud";
        };
    }

    private static ResponseEntity<ErrorResponse> responder(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).body(new ErrorResponse(estado.value(), mensaje));
    }
}
