package com.example.appcimuc.viewmodel

import com.example.appcimuc.repository.AppRepository
import org.junit.Assert.*
import org.junit.Test

class ContactoViewModelTest {
    private fun completar(vm: ContactoViewModel) {
        vm.cambiarNombre("  Persona ficticia "); vm.cambiarCorreo(" demo@example.test "); vm.cambiarMensaje(" Consulta ficticia ")
    }

    @Test fun proyectoDesconocidoNoPermiteEditarNiAvanzar() {
        val vm = ContactoViewModel("proy-inexistente")
        vm.cambiarNombre("Persona"); vm.cambiarCorreo("demo@example.test"); vm.cambiarMensaje("Hola")
        assertFalse(vm.revisar())
        assertEquals(ContactoUiState(), vm.uiState.value)
    }

    @Test fun revisarVacioMuestraTresErroresYNoAvanza() {
        val vm = ContactoViewModel("proy-energia")
        assertFalse(vm.revisar())
        val errores = vm.uiState.value.errores
        assertEquals("Ingresa tu nombre.", errores.nombre)
        assertEquals("Ingresa tu correo electrónico.", errores.correo)
        assertEquals("Escribe un mensaje.", errores.mensaje)
        assertEquals(PasoContacto.FORMULARIO, vm.uiState.value.paso)
    }

    @Test fun corregirUnCampoSoloRevalidaEseCampo() {
        val vm = ContactoViewModel("proy-energia")
        // Antes del primer intento no se muestran errores mientras se escribe.
        vm.cambiarCorreo("sin-arroba")
        assertNull(vm.uiState.value.errores.correo)
        vm.revisar()
        assertEquals("Ingresa un correo válido, por ejemplo nombre@ejemplo.cl.", vm.uiState.value.errores.correo)
        vm.cambiarNombre("Persona")
        assertNull(vm.uiState.value.errores.nombre)
        assertNotNull(vm.uiState.value.errores.correo)
        assertNotNull(vm.uiState.value.errores.mensaje)
        vm.cambiarCorreo("demo@example.test")
        assertNull(vm.uiState.value.errores.correo)
        vm.cambiarMensaje("  ")
        assertEquals("Escribe un mensaje.", vm.uiState.value.errores.mensaje)
    }

    @Test fun formatosDeCorreoInvalidosYValidos() {
        val invalidos = listOf("a@b", ".a@example.test", "a.@example.test", "a..b@example.test", "a@-b.cl",
            "a b@example.test", "${"a".repeat(65)}@example.test", "a@${"b".repeat(250)}.cl")
        for (correo in invalidos) assertNotNull(correo, errorCorreo(correo))
        assertEquals("Ingresa tu correo electrónico.", errorCorreo("   "))
        for (correo in listOf("nombre@ejemplo.cl", " a.b+c@sub.example.test ", "${"a".repeat(64)}@example.test"))
            assertNull(correo, errorCorreo(correo))
    }

    @Test fun flujoCompletoRecortaBloqueaEdicionEnResumenYLimpiaAlConfirmar() {
        val vm = ContactoViewModel("proy-energia", AppRepository())
        assertFalse(vm.confirmar()) // no se puede confirmar desde el formulario
        completar(vm)
        assertTrue(vm.revisar())
        val resumen = vm.uiState.value
        assertEquals(PasoContacto.RESUMEN, resumen.paso)
        assertEquals("Persona ficticia", resumen.nombre)
        assertEquals("demo@example.test", resumen.correo)
        assertEquals("Consulta ficticia", resumen.mensaje)
        vm.cambiarNombre("Cambio no permitido")
        assertEquals("Persona ficticia", vm.uiState.value.nombre)
        assertFalse(vm.revisar()) // ya está en resumen
        vm.editar()
        assertEquals(PasoContacto.FORMULARIO, vm.uiState.value.paso)
        assertEquals("Persona ficticia", vm.uiState.value.nombre) // el borrador se conserva
        assertTrue(vm.revisar())
        assertTrue(vm.confirmar())
        val final = vm.uiState.value
        assertEquals(PasoContacto.CONFIRMACION, final.paso)
        assertEquals("", final.nombre); assertEquals("", final.correo); assertEquals("", final.mensaje)
        assertEquals("proy-energia", final.proyecto!!.id)
        assertFalse(vm.confirmar())
        vm.editar()
        assertEquals(PasoContacto.CONFIRMACION, vm.uiState.value.paso)
    }

    @Test fun confirmarConResumenInconsistenteVuelveAlFormularioConErrores() {
        val proyecto = AppRepository().getProyecto("proy-energia")
        val invalido = ContactoUiState(proyecto, "Persona", "malo", "Mensaje", paso = PasoContacto.RESUMEN)
        val vuelto = confirmarContacto(invalido)
        assertEquals(PasoContacto.FORMULARIO, vuelto.paso)
        assertNotNull(vuelto.errores.correo)
        assertEquals("malo", vuelto.correo)
        val sinProyecto = ContactoUiState(null, "Persona", "demo@example.test", "Mensaje", paso = PasoContacto.RESUMEN)
        assertEquals(PasoContacto.FORMULARIO, confirmarContacto(sinProyecto).paso)
        // Sin proyecto, revisar no valida ni avanza aunque los datos sean válidos.
        val formularioSinProyecto = sinProyecto.copy(paso = PasoContacto.FORMULARIO)
        assertSame(formularioSinProyecto, revisarContacto(formularioSinProyecto))
    }

    @Test fun fabricaCreaSoloContactoViewModel() {
        val fabrica = ContactoViewModel.factory("proy-mezclas")
        val vm = fabrica.create(ContactoViewModel::class.java)
        assertEquals("proy-mezclas", vm.uiState.value.proyecto!!.id)
        assertThrows(IllegalArgumentException::class.java) { fabrica.create(MainViewModel::class.java) }
    }
}
