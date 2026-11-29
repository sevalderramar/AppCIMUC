import com.example.appcimuc.model.RespaldoLocal
import com.example.appcimuc.viewmodel.*

// Harness JVM existente, sin frameworks nuevos. No demuestra permisos SAF ni rotación Android.
private var checks = 0
private fun verificar(valor: Boolean, mensaje: String) {
    check(valor) { mensaje }
    checks++
}

fun main() {
    val vm = ParticipacionViewModel("proy-energia")
    val pdf = RespaldoLocal("content://ficticio/respaldo.pdf", "respaldo-demo.pdf")
    val imagen = RespaldoLocal("content://ficticio/imagen.png", "imagen-demo.png")
    vm.seleccionarRespaldo(pdf)
    verificar(vm.uiState.value.aporte.respaldo == null, "ignora selección con flujo cerrado")
    vm.abrir(TipoParticipacion.APORTE)
    vm.cambiar(TipoParticipacion.APORTE, CampoParticipacion.NOMBRE, "Persona Ficticia")
    vm.cambiar(TipoParticipacion.APORTE, CampoParticipacion.CORREO, "persona@example.test")
    vm.cambiar(TipoParticipacion.APORTE, CampoParticipacion.ASUNTO, "Ensayo ficticio")
    vm.cambiar(TipoParticipacion.APORTE, CampoParticipacion.INFORMACION, "Información sintética")
    vm.cambiar(TipoParticipacion.APORTE, CampoParticipacion.FUENTE, "Referencia textual, 2026")
    val valores = vm.uiState.value.aporte.valores
    val sinRespaldo = vm.uiState.value
    vm.seleccionarRespaldo(null)
    verificar(vm.uiState.value == sinRespaldo, "cancelar sin selección no modifica el formulario")
    vm.seleccionarRespaldo(pdf)
    verificar(vm.uiState.value.aporte.respaldo == pdf, "selecciona PDF")
    verificar(vm.uiState.value.aporte.valores == valores, "seleccionar conserva todos los campos")
    verificar(vm.uiState.value.aporte.errores.isEmpty(), "selección no agrega errores de validez")
    val conPdf = vm.uiState.value
    vm.seleccionarRespaldo(null)
    verificar(vm.uiState.value == conPdf, "cancelar conserva respaldo previo y demás estado")
    vm.seleccionarRespaldo(imagen)
    verificar(vm.uiState.value.aporte.respaldo == imagen, "reemplazo por imagen")
    verificar(vm.uiState.value.aporte.valores == valores, "reemplazo conserva campos y fuente")
    vm.errorRespaldo("No se pudo leer el respaldo ficticio")
    verificar(vm.uiState.value.aporte.respaldo == imagen, "fallo conserva selección anterior")
    verificar(vm.uiState.value.aporte.errorRespaldo != null, "fallo tiene mensaje independiente")
    verificar(vm.uiState.value.aporte.errores.isEmpty(), "fallo de archivo no invalida aporte")
    vm.seleccionarRespaldo(pdf)
    verificar(vm.uiState.value.aporte.errorRespaldo == null, "nueva selección limpia error local")
    vm.quitarRespaldo()
    verificar(vm.uiState.value.aporte.respaldo == null, "quitar elimina solo respaldo")
    verificar(vm.uiState.value.aporte.valores == valores, "quitar conserva campos")
    vm.seleccionarRespaldo(pdf)
    vm.cerrar()
    verificar(vm.uiState.value.aporte == FormularioParticipacion(), "cerrar limpia selección y formulario")
    vm.errorRespaldo("resultado tardío")
    vm.seleccionarRespaldo(imagen)
    verificar(vm.uiState.value.aporte == FormularioParticipacion(), "ignora resultados con flujo cerrado")
    vm.abrir(TipoParticipacion.APORTE)
    verificar(vm.uiState.value.aporte.respaldo == null, "reabrir no recupera respaldo anterior")
    vm.seleccionarRespaldo(pdf)
    verificar(!vm.enviar(TipoParticipacion.APORTE), "archivo opcional no sustituye campos obligatorios")
    verificar(vm.uiState.value.aporte.respaldo == pdf, "validación fallida conserva respaldo")
    verificar(vm.uiState.value.aporte.errores.size == 4, "se mantienen cuatro obligatorios")
    vm.cerrar()
    vm.abrir(TipoParticipacion.POSTULACION)
    val postulacion = vm.uiState.value
    vm.seleccionarRespaldo(pdf)
    vm.errorRespaldo("no aplica")
    vm.quitarRespaldo()
    verificar(vm.uiState.value == postulacion, "postulación no admite operaciones de respaldo")
    vm.cerrar()

    for (adjunto in listOf(null, pdf)) {
        vm.abrir(TipoParticipacion.APORTE)
        for (campo in listOf(CampoParticipacion.NOMBRE, CampoParticipacion.ASUNTO, CampoParticipacion.INFORMACION)) {
            vm.cambiar(TipoParticipacion.APORTE, campo, "Dato ficticio")
        }
        vm.cambiar(TipoParticipacion.APORTE, CampoParticipacion.CORREO, "persona@example.test")
        vm.seleccionarRespaldo(adjunto)
        vm.errorRespaldo("Fallo opcional, no afecta validez")
        verificar(vm.enviar(TipoParticipacion.APORTE), "aporte válido finaliza con o sin respaldo/fuente")
        verificar(vm.uiState.value.modal == ModalParticipacion.EXITO_APORTE, "confirmación sigue simulada")
        verificar(vm.uiState.value.aporte == FormularioParticipacion(), "finalizar limpia URI, nombre y error")
        verificar(!vm.enviar(TipoParticipacion.APORTE), "no repite envío finalizado")
        vm.cerrar()
    }
    println("$checks comprobaciones JVM de respaldo correctas. Sin pruebas de proveedor SAF/lifecycle Android.")
}
