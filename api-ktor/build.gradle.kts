plugins {
    kotlin("jvm") version "2.1.21"
    kotlin("plugin.serialization") version "2.1.21"
    id("com.google.protobuf") version "0.9.4"
    application
}

group = "replay"
version = "0.1.0"

application {
    mainClass.set("replay.ApplicationKt")
}

kotlin { jvmToolchain(21) }

repositories { mavenCentral() }

val ktorVersion = "3.1.3"
val exposedVersion = "0.61.0"
val grpcVersion = "1.72.0"
val protobufVersion = "3.25.5"

// Os contratos ficam em protos/ na raiz e são compartilhados com o serviço Go.
sourceSets {
    main {
        proto { srcDir("../protos") }
    }
}

protobuf {
    protoc { artifact = "com.google.protobuf:protoc:$protobufVersion" }
    plugins {
        create("grpc") { artifact = "io.grpc:protoc-gen-grpc-java:$grpcVersion" }
    }
    generateProtoTasks {
        all().forEach { it.plugins { create("grpc") } }
    }
}

dependencies {
    // Ktor
    implementation("io.ktor:ktor-server-core:$ktorVersion")
    implementation("io.ktor:ktor-server-netty:$ktorVersion")
    implementation("io.ktor:ktor-server-content-negotiation:$ktorVersion")
    implementation("io.ktor:ktor-serialization-kotlinx-json:$ktorVersion")
    implementation("io.ktor:ktor-server-status-pages:$ktorVersion")

    // OpenAPI gerado do código + Swagger UI
    implementation("io.github.smiley4:ktor-openapi:5.0.0")
    implementation("io.github.smiley4:ktor-swagger-ui:5.0.0")

    // Persistência
    implementation("org.jetbrains.exposed:exposed-core:$exposedVersion")
    implementation("org.jetbrains.exposed:exposed-jdbc:$exposedVersion")
    implementation("org.postgresql:postgresql:42.7.5")
    implementation("com.zaxxer:HikariCP:6.3.0")
    implementation("org.flywaydb:flyway-core:11.8.0")
    implementation("org.flywaydb:flyway-database-postgresql:11.8.0")

    // gRPC (cliente do serviço de notificações)
    implementation("io.grpc:grpc-netty-shaded:$grpcVersion")
    implementation("io.grpc:grpc-protobuf:$grpcVersion")
    implementation("io.grpc:grpc-stub:$grpcVersion")
    implementation("com.google.protobuf:protobuf-java:$protobufVersion")
    compileOnly("org.apache.tomcat:annotations-api:6.0.53")

    implementation("ch.qos.logback:logback-classic:1.5.18")

    // Testes
    testImplementation(kotlin("test"))
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.testcontainers:postgresql:1.21.4")
    testImplementation("com.tngtech.archunit:archunit-junit5:1.4.0")
    testImplementation("io.grpc:grpc-inprocess:$grpcVersion")
}

tasks.test {
    useJUnitPlatform()
}
