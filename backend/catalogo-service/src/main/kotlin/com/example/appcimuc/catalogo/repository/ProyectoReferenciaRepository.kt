package com.example.appcimuc.catalogo.repository

import com.example.appcimuc.catalogo.model.ProyectoReferencia
import org.springframework.data.jpa.repository.JpaRepository

interface ProyectoReferenciaRepository : JpaRepository<ProyectoReferencia, String>
