package replay.grpc

import io.grpc.ManagedChannel
import io.grpc.Server
import io.grpc.Status
import io.grpc.inprocess.InProcessChannelBuilder
import io.grpc.inprocess.InProcessServerBuilder
import io.grpc.stub.StreamObserver
import java.math.BigDecimal
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.runBlocking
import replay.adaptadores.grpc.NotificadorGrpc
import replay.dominio.*
import replay.notificacao.v1.EnviarNotificacaoRequest
import replay.notificacao.v1.EnviarNotificacaoResponse
import replay.notificacao.v1.NotificacaoServiceGrpc

/** Testa o cliente gRPC da API contra um servidor em memória que imita o serviço Go. */
class NotificadorGrpcTest {
    private val servidores = mutableListOf<Server>()
    private val canais = mutableListOf<ManagedChannel>()

    private val anuncio = Anuncio(
        id = 1, usuarioId = 1, titulo = "Abbey Road", artista = "The Beatles",
        formato = Formato.CD, estado = Estado.USADO, preco = BigDecimal("42.00"),
    )

    private fun canalPara(impl: NotificacaoServiceGrpc.NotificacaoServiceImplBase): ManagedChannel {
        val nome = InProcessServerBuilder.generateName()
        servidores += InProcessServerBuilder.forName(nome).addService(impl).build().start()
        return InProcessChannelBuilder.forName(nome).build().also { canais += it }
    }

    @AfterTest
    fun limpar() {
        canais.forEach { it.shutdownNow() }
        servidores.forEach { it.shutdownNow() }
    }

    @Test
    fun `envia a notificação e devolve o resultado`() = runBlocking {
        val recebido = AtomicReference<EnviarNotificacaoRequest>()
        val canal = canalPara(object : NotificacaoServiceGrpc.NotificacaoServiceImplBase() {
            override fun enviarNotificacao(
                request: EnviarNotificacaoRequest,
                responseObserver: StreamObserver<EnviarNotificacaoResponse>,
            ) {
                recebido.set(request)
                responseObserver.onNext(
                    EnviarNotificacaoResponse.newBuilder().setEnviados(1).addFalhas("b@falha.com").build(),
                )
                responseObserver.onCompleted()
            }
        })

        val r = NotificadorGrpc(canal).avisarNovoAnuncio(anuncio, listOf("a@x.com", "b@falha.com"))

        assertEquals(1, r.enviados)
        assertEquals(listOf("b@falha.com"), r.falhas)
        assertEquals(listOf("a@x.com", "b@falha.com"), recebido.get().destinatariosList)
        assertTrue(recebido.get().mensagem.contains("Abbey Road"))
    }

    @Test
    fun `serviço fora do ar vira NotificadorIndisponivel`() {
        val canal = InProcessChannelBuilder.forName("ninguem-escuta-aqui").build().also { canais += it }
        assertFailsWith<NotificadorIndisponivel> {
            runBlocking { NotificadorGrpc(canal).avisarNovoAnuncio(anuncio, listOf("a@x.com")) }
        }
    }

    @Test
    fun `estourar o prazo vira NotificadorIndisponivel e não trava a API`() {
        val canal = canalPara(object : NotificacaoServiceGrpc.NotificacaoServiceImplBase() {
            override fun enviarNotificacao(
                request: EnviarNotificacaoRequest,
                responseObserver: StreamObserver<EnviarNotificacaoResponse>,
            ) {
                Thread.sleep(2_000)
            }
        })
        val inicio = System.currentTimeMillis()

        val erro = assertFailsWith<NotificadorIndisponivel> {
            runBlocking { NotificadorGrpc(canal, prazo = 150.milliseconds).avisarNovoAnuncio(anuncio, listOf("a@x.com")) }
        }

        assertTrue(erro.message!!.contains("DEADLINE_EXCEEDED"))
        assertTrue(System.currentTimeMillis() - inicio < 1_500, "deveria respeitar o prazo de 150 ms")
    }

    @Test
    fun `INVALID_ARGUMENT do servidor vira NotificadorIndisponivel`() {
        val canal = canalPara(object : NotificacaoServiceGrpc.NotificacaoServiceImplBase() {
            override fun enviarNotificacao(
                request: EnviarNotificacaoRequest,
                responseObserver: StreamObserver<EnviarNotificacaoResponse>,
            ) {
                responseObserver.onError(Status.INVALID_ARGUMENT.withDescription("e-mail inválido").asRuntimeException())
            }
        })
        val erro = assertFailsWith<NotificadorIndisponivel> {
            runBlocking { NotificadorGrpc(canal).avisarNovoAnuncio(anuncio, listOf("x")) }
        }
        assertTrue(erro.message!!.contains("INVALID_ARGUMENT"))
    }
}
