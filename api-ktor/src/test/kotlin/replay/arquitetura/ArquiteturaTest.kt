package replay.arquitetura

import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.junit.AnalyzeClasses
import com.tngtech.archunit.junit.ArchTest
import com.tngtech.archunit.lang.ArchRule
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses

/** Falha o build se o domínio ou os casos de uso passarem a depender de framework, banco ou gRPC. */
@AnalyzeClasses(packages = ["replay"], importOptions = [ImportOption.DoNotIncludeTests::class])
class ArquiteturaTest {

    @JvmField
    @ArchTest
    val dominioNaoDependeDeInfraestrutura: ArchRule = noClasses()
        .that().resideInAPackage("replay.dominio..")
        .should().dependOnClassesThat().resideInAnyPackage(
            "io.ktor..", "org.jetbrains.exposed..", "java.sql..", "javax.sql..",
            "com.zaxxer..", "org.flywaydb..", "io.grpc..", "com.google.protobuf..",
            "replay.notificacao..", "replay.adaptadores..", "replay.casosdeuso..",
        )
        .because("o domínio é Kotlin puro")

    @JvmField
    @ArchTest
    val casosDeUsoNaoDependemDeAdaptadores: ArchRule = noClasses()
        .that().resideInAPackage("replay.casosdeuso..")
        .should().dependOnClassesThat().resideInAnyPackage(
            "io.ktor..", "org.jetbrains.exposed..", "java.sql..", "javax.sql..",
            "com.zaxxer..", "org.flywaydb..", "io.grpc..", "com.google.protobuf..",
            "replay.notificacao..", "replay.adaptadores..",
        )
        .because("casos de uso falam só com as portas do domínio")

    @JvmField
    @ArchTest
    val httpNaoConheceOBanco: ArchRule = noClasses()
        .that().resideInAPackage("replay.adaptadores.http..")
        .should().dependOnClassesThat().resideInAnyPackage(
            "org.jetbrains.exposed..", "replay.adaptadores.banco..",
        )
        .because("as rotas usam os casos de uso, nunca o banco direto")
}
