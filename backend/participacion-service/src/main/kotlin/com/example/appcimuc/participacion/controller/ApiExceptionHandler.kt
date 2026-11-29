package com.example.appcimuc.participacion.controller

import com.example.appcimuc.participacion.dto.ApiError
import com.example.appcimuc.participacion.service.*
import jakarta.persistence.OptimisticLockException
import jakarta.validation.ConstraintViolationException
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.HttpMediaTypeNotSupportedException
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.HandlerMethodValidationException
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException

@RestControllerAdvice
class ApiExceptionHandler {
    private fun error(status: Int, codigo: String, mensaje: String) = ResponseEntity.status(status).body(ApiError(codigo, mensaje))
    @ExceptionHandler(SolicitudNoEncontrada::class)
    fun noEncontrada() = error(404, "SOLICITUD_NO_ENCONTRADA", "No existe la solicitud solicitada.")
    @ExceptionHandler(ConflictoSolicitud::class, OptimisticLockingFailureException::class, OptimisticLockException::class)
    fun conflicto() = error(409, "CONFLICTO_SOLICITUD", "La versión o el estado de la solicitud no permiten esta operación.")
    @ExceptionHandler(ProyectoNoElegible::class)
    fun noElegible() = error(422, "PROYECTO_NO_ELEGIBLE", "El proyecto no existe o no está habilitado para postular.")
    @ExceptionHandler(CatalogoNoDisponible::class)
    fun catalogo() = error(503, "CATALOGO_NO_DISPONIBLE", "No se pudo verificar el proyecto. Intenta más tarde.")
    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun camposInvalidos(ex: MethodArgumentNotValidException): ResponseEntity<ApiError> {
        val campos = ex.bindingResult.fieldErrors.associate { fallo ->
            fallo.field to when (fallo.code) {
                "NotBlank" -> "Completa este campo."
                "Email" -> "Ingresa un correo válido."
                "Size" -> when (fallo.field) {
                    "nombre", "institucion" -> "Máximo 120 caracteres."
                    "correo" -> "Máximo 254 caracteres."
                    "motivacion" -> "Máximo 2000 caracteres."
                    else -> "Revisa la longitud de este campo."
                }
                else -> "Revisa este campo."
            }
        }
        return ResponseEntity.badRequest().body(ApiError("ENTRADA_INVALIDA", "Revisa los campos y parámetros de la solicitud.", campos))
    }
    @ExceptionHandler(EntradaInvalida::class,
        HttpMessageNotReadableException::class, MethodArgumentTypeMismatchException::class,
        MissingServletRequestParameterException::class, ConstraintViolationException::class,
        HandlerMethodValidationException::class)
    fun invalida() = error(400, "ENTRADA_INVALIDA", "Revisa los campos y parámetros de la solicitud.")
    @ExceptionHandler(HttpRequestMethodNotSupportedException::class)
    fun metodo() = error(405, "METODO_NO_PERMITIDO", "Método no permitido.")
    @ExceptionHandler(HttpMediaTypeNotSupportedException::class)
    fun formato() = error(415, "FORMATO_NO_SOPORTADO", "Usa contenido JSON.")
    @ExceptionHandler(Exception::class)
    fun inesperado() = error(500, "ERROR_INTERNO", "No se pudo completar la operación.")
}
