import java.net.URI
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    jacoco
}

jacoco { toolVersion = "0.8.13" }

// Etapa 4.7: firma release sin secretos en el repositorio. Fuente: keystore.properties (ignorado
// por Git, ver keystore.properties.example) o variables APPCIMUC_*. Nunca se imprimen los valores.
val propiedadesFirma = Properties().apply {
    val archivo = rootProject.file("keystore.properties")
    if (archivo.isFile) archivo.inputStream().use { load(it) }
}
fun datoFirma(clave: String, variable: String): String? =
    propiedadesFirma.getProperty(clave)?.takeIf { it.isNotBlank() }
        ?: System.getenv(variable)?.takeIf { it.isNotBlank() }
val firmaRelease = mapOf(
    "storeFile" to datoFirma("storeFile", "APPCIMUC_STORE_FILE"),
    "storePassword" to datoFirma("storePassword", "APPCIMUC_STORE_PASSWORD"),
    "keyAlias" to datoFirma("keyAlias", "APPCIMUC_KEY_ALIAS"),
    "keyPassword" to datoFirma("keyPassword", "APPCIMUC_KEY_PASSWORD")
)
val faltantesFirma = firmaRelease.filterValues { it == null }.keys

android {
    namespace = "com.example.appcimuc"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.appcimuc"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    val urlDebug = providers.gradleProperty("participacionBaseUrl").orElse("http://10.0.2.2:8082/").get()
    val uriDebug = URI(urlDebug)
    require(uriDebug.scheme in listOf("http", "https") && uriDebug.host in listOf("10.0.2.2", "127.0.0.1") &&
        uriDebug.userInfo == null && uriDebug.query == null && uriDebug.fragment == null && urlDebug.endsWith("/")) {
        "participacionBaseUrl debe ser una URL local del emulador, sin secretos y terminada en /."
    }
    // Etapa 4.7: release evaluado en EMULADOR. Sin valor por defecto: si falta, queda "" y los
    // repositorios fallan de forma controlada sin red. Si se entrega, solo host 10.0.2.2.
    val urlRelease = providers.gradleProperty("participacionReleaseUrl").orElse("").get()
    if (urlRelease.isNotEmpty()) {
        val uriRelease = URI(urlRelease)
        require(uriRelease.scheme in listOf("http", "https") && uriRelease.host == "10.0.2.2" &&
            uriRelease.userInfo == null && uriRelease.query == null && uriRelease.fragment == null &&
            urlRelease.endsWith("/")) {
            "participacionReleaseUrl debe usar http(s)://10.0.2.2, sin credenciales ni query y terminar en /."
        }
    }
    signingConfigs {
        // Solo se crea con datos completos; si faltan, verificarFirmaRelease detiene el release.
        if (faltantesFirma.isEmpty()) create("release") {
            storeFile = file(firmaRelease.getValue("storeFile")!!)
            storePassword = firmaRelease.getValue("storePassword")
            keyAlias = firmaRelease.getValue("keyAlias")
            keyPassword = firmaRelease.getValue("keyPassword")
        }
    }
    buildTypes {
        getByName("debug") { buildConfigField("String", "PARTICIPACION_BASE_URL", "\"$urlDebug\"") }
        getByName("release") {
            buildConfigField("String", "PARTICIPACION_BASE_URL", "\"$urlRelease\"")
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    // Preferences 1.1.1: Kotlin 1.8.22/coroutines 1.7.3, compatibles con la base.
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3")
    testImplementation("com.squareup.okhttp3:mockwebserver:3.14.9")
}

// Etapa 4.5: cobertura JVM de pruebas unitarias debug (sin dispositivo ni androidTest).
tasks.withType<Test>().configureEach {
    extensions.configure<JacocoTaskExtension> {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}

// Exclusiones justificadas en docs/validacion/cobertura/ESTADO.md: generado, tema,
// Activity y pantallas Compose puramente declarativas. Los archivos ui con lógica se miden.
val exclusionesCobertura = listOf(
    "**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*",
    "**/ComposableSingletons*",
    "**/MainActivity*",
    "**/ui/theme/**",
    "**/ui/navigation/AppNavHostKt*",
    "**/ui/CatalogoLayoutKt*", "**/ui/CimComponentsKt*", "**/ui/ContactoScreenKt*",
    "**/ui/DetalleCapacidadScreenKt*", "**/ui/DetalleIntegranteScreenKt*",
    "**/ui/DetalleProyectoScreenKt*", "**/ui/ExplorarScreenKt*", "**/ui/HomeScreenKt*",
    "**/ui/RecursoProyectoDialogKt*", "**/ui/SolicitudesScreenKt*",
    // Opción C (etapa 4.5): su lógica se extrajo a viewmodel/repository; quedan solo Compose.
    "**/ui/ParticipacionModalesKt*", "**/ui/RespaldoAporteSelectorKt*",
    // Solo Compose declarativo; validación/red/estados de contexto permanecen medidos.
    "**/ui/ContextoMaterialCardKt*"
)
val clasesCobertura = files(
    fileTree(layout.buildDirectory.dir("tmp/kotlin-classes/debug")) { exclude(exclusionesCobertura) },
    fileTree(layout.buildDirectory.dir("intermediates/javac/debug/compileDebugJavaWithJavac/classes")) { exclude(exclusionesCobertura) }
)

tasks.register<JacocoReport>("jacocoDebugUnitTestReport") {
    group = "verification"
    description = "Informe JaCoCo HTML/XML de testDebugUnitTest."
    dependsOn("testDebugUnitTest")
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
    classDirectories.setFrom(clasesCobertura)
    sourceDirectories.setFrom(files("src/main/java", "src/main/kotlin"))
    executionData.setFrom(layout.buildDirectory.file("jacoco/testDebugUnitTest.exec"))
}

// Umbral 80% de líneas en el alcance documentado; -PcoberturaMinimaLineas solo para comprobar el fallo.
tasks.register<JacocoCoverageVerification>("jacocoDebugUnitTestCoverageVerification") {
    group = "verification"
    description = "Falla si la cobertura de líneas de testDebugUnitTest baja del mínimo."
    dependsOn("testDebugUnitTest")
    classDirectories.setFrom(clasesCobertura)
    sourceDirectories.setFrom(files("src/main/java", "src/main/kotlin"))
    executionData.setFrom(layout.buildDirectory.file("jacoco/testDebugUnitTest.exec"))
    violationRules {
        rule {
            limit {
                counter = "LINE"
                minimum = providers.gradleProperty("coberturaMinimaLineas").orElse("0.80").get().toBigDecimal()
            }
        }
    }
}

// Falla solo al construir release (debug no depende de esto), con mensaje sin valores secretos.
val verificarFirmaRelease = tasks.register("verificarFirmaRelease") {
    group = "verification"
    description = "Comprueba que la firma release esté configurada fuera del repositorio."
    doFirst {
        check(faltantesFirma.isEmpty()) {
            "Firma release no configurada: faltan ${faltantesFirma.joinToString()}. Copia " +
                "keystore.properties.example a keystore.properties (ignorado por Git) o define " +
                "APPCIMUC_STORE_FILE, APPCIMUC_STORE_PASSWORD, APPCIMUC_KEY_ALIAS y APPCIMUC_KEY_PASSWORD."
        }
        check(file(firmaRelease.getValue("storeFile")!!).isFile) {
            "Firma release: no existe el archivo indicado en storeFile/APPCIMUC_STORE_FILE."
        }
    }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(verificarFirmaRelease) }
