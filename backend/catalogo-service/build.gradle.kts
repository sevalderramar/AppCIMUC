import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.0.21"
    kotlin("plugin.spring") version "2.0.21"
    kotlin("plugin.jpa") version "2.0.21"
    id("org.springframework.boot") version "3.5.16"
    id("io.spring.dependency-management") version "1.1.7"
    jacoco
}

group = "com.example.appcimuc"
version = "0.0.1-SNAPSHOT"

java {
    toolchain { languageVersion = JavaLanguageVersion.of(21) }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_21
        freeCompilerArgs.add("-Xjsr305=strict")
    }
}

// Mantiene compilador y librería Kotlin alineados, independientemente de Android.
extra["kotlin.version"] = "2.0.21"

repositories { mavenCentral() }

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("org.flywaydb:flyway-core")
    runtimeOnly("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform { excludeTags("postgres") }
}

// Ejecución explícita: necesita una base PostgreSQL dedicada, no H2 ni mocks.
tasks.register<Test>("postgresTest") {
    description = "Verifica migraciones, JPA y HTTP contra PostgreSQL real configurado por entorno."
    group = "verification"
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform { includeTags("postgres") }
    shouldRunAfter(tasks.test)
}

// Etapa 4.5: cobertura solo de `test`; postgresTest queda fuera del informe.
jacoco { toolVersion = "0.8.13" }
tasks.jacocoTestReport {
    dependsOn(tasks.test)
    executionData.setFrom(layout.buildDirectory.file("jacoco/test.exec"))
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
    // Arranque Spring sin lógica propia (main/runApplication).
    classDirectories.setFrom(sourceSets.main.get().output.classesDirs.asFileTree.matching { exclude("**/*Application*") })
}
// Umbral 80% de líneas sobre el mismo alcance del informe; -PcoberturaMinimaLineas solo para comprobar el fallo.
tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.test)
    executionData.setFrom(layout.buildDirectory.file("jacoco/test.exec"))
    classDirectories.setFrom(sourceSets.main.get().output.classesDirs.asFileTree.matching { exclude("**/*Application*") })
    violationRules {
        rule {
            limit {
                counter = "LINE"
                minimum = providers.gradleProperty("coberturaMinimaLineas").orElse("0.80").get().toBigDecimal()
            }
        }
    }
}
