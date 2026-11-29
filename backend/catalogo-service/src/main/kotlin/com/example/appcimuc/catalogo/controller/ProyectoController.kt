package com.example.appcimuc.catalogo.controller

import com.example.appcimuc.catalogo.dto.ProyectoReferenciaDto
import com.example.appcimuc.catalogo.service.ProyectoService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/proyectos")
class ProyectoController(private val service: ProyectoService) {
    @GetMapping("/{id}")
    fun obtener(@PathVariable id: String): ProyectoReferenciaDto = service.obtener(id)
}
