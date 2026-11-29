package com.example.appcimuc.catalogo.controller

import com.example.appcimuc.catalogo.dto.ApiError
import com.example.appcimuc.catalogo.service.ProyectoNoEncontradoException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class ApiExceptionHandler {
    @ExceptionHandler(ProyectoNoEncontradoException::class)
    fun noEncontrado(): ResponseEntity<ApiError> = ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(ApiError("PROYECTO_NO_ENCONTRADO", "No existe el proyecto solicitado."))
}
