package com.example.appcimuc.participacion.controller

import com.example.appcimuc.participacion.dto.*
import com.example.appcimuc.participacion.service.SolicitudService
import jakarta.validation.Valid
import jakarta.validation.constraints.PositiveOrZero
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.*
import java.net.URI
import java.util.UUID

@Validated
@RestController
@RequestMapping("/api/v1/solicitudes")
class SolicitudController(private val service: SolicitudService) {
    @PostMapping
    fun crear(@Valid @RequestBody request: CrearSolicitudRequest): ResponseEntity<SolicitudDto> {
        val dto = service.crear(request)
        return ResponseEntity.created(URI.create("/api/v1/solicitudes/${dto.id}")).body(dto)
    }
    @GetMapping
    fun listar(@RequestParam(required = false) proyectoId: String?, @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int) = service.listar(proyectoId, page, size)
    @GetMapping("/{id}") fun obtener(@PathVariable id: UUID) = service.obtener(id)
    @PutMapping("/{id}")
    fun editar(@PathVariable id: UUID, @Valid @RequestBody request: EditarSolicitudRequest) = service.editar(id, request)
    @PatchMapping("/{id}/estado")
    fun cancelar(@PathVariable id: UUID, @Valid @RequestBody request: CambiarEstadoRequest) = service.cancelar(id, request)
    @DeleteMapping("/{id}")
    fun eliminar(@PathVariable id: UUID, @RequestParam @PositiveOrZero version: Long): ResponseEntity<Void> {
        service.eliminar(id, version)
        return ResponseEntity.noContent().build()
    }
}
