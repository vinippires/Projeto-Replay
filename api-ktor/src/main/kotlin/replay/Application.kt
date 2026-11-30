package replay

import io.github.smiley4.ktoropenapi.OpenApi
import io.github.smiley4.ktoropenapi.openApi
import io.github.smiley4.ktorswaggerui.swaggerUI
import io.grpc.ManagedChannelBuilder
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.json.Json
import replay.adaptadores.banco.*
import replay.adaptadores.grpc.NotificadorGrpc
import replay.adaptadores.http.configurarErros
import replay.adaptadores.http.rotasAnuncios
import replay.adaptadores.http.rotasUsuarios
import replay.casosdeuso.ServicoAnuncio
import replay.casosdeuso.ServicoUsuario

fun main() {
    val porta = (System.getenv("PORT") ?: "8080").toInt()
    embeddedServer(Netty, port = porta, host = "0.0.0.0", module = Application::modulo).start(wait = true)
}

fun Application.modulo() {
    // Banco: pool -> migrações Flyway -> Exposed
    val ds = criarDataSource()
    migrar(ds)
    conectar(ds)

    // Canal gRPC para o serviço Go. O canal só conecta na primeira chamada,
    // então a API sobe e responde mesmo com o serviço Go fora do ar.
    val enderecoNotificacoes = System.getenv("NOTIFICACOES_ADDR") ?: "localhost:50051"
    val canal = ManagedChannelBuilder.forTarget(enderecoNotificacoes).usePlaintext().build()
    monitor.subscribe(ApplicationStopped) { canal.shutdown() }

    // Composição das camadas (única classe que conhece as implementações concretas)
    val repoUsuario = RepositorioUsuarioExposed()
    val repoAnuncio = RepositorioAnuncioExposed()
    val servicoUsuario = ServicoUsuario(repoUsuario)
    val servicoAnuncio = ServicoAnuncio(repoAnuncio, repoUsuario, NotificadorGrpc(canal))

    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true; prettyPrint = true })
    }
    install(OpenApi) {
        info {
            title = "Replay API"
            version = "1.0.0"
            description = "API de anúncios de CDs e DVDs usados (CRUD de Usuários e Anúncios, com notificações via gRPC)."
        }
    }
    configurarErros()

    routing {
        route("/api.json") { openApi() }
        route("/swagger") { swaggerUI("/api.json") }
        get("/saude") { call.respondText("ok") }
        rotasUsuarios(servicoUsuario, servicoAnuncio)
        rotasAnuncios(servicoAnuncio)
    }
}
