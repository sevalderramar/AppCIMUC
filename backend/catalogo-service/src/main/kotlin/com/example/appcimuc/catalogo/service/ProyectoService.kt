package com.example.appcimuc.catalogo.service

import com.example.appcimuc.catalogo.dto.ProyectoReferenciaDto
import com.example.appcimuc.catalogo.repository.ProyectoReferenciaRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

class ProyectoNoEncontradoException : RuntimeException()

@Service
class ProyectoService(private val repository: ProyectoReferenciaRepository) {
    @Transactional(readOnly = true)
    fun obtener(id: String): ProyectoReferenciaDto = ProyectoReferenciaDto.desde(
        repository.findById(id).orElseThrow { ProyectoNoEncontradoException() }
    )
}
