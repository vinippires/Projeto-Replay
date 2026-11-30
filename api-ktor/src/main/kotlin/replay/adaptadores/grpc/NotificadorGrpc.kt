package replay.adaptadores.grpc

import io.grpc.ManagedChannel
import io.grpc.Status
import io.grpc.StatusRuntimeException
import java.util.concurrent.TimeUnit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.slf4j.LoggerFactory
import replay.dominio.Anuncio
import replay.dominio.Notificador
import replay.dominio.NotificadorIndisponivel
import replay.dominio.ResultadoNotificacao
import replay.notificacao.v1.EnviarNotificacaoRequest
import replay.notificacao.v1.NotificacaoServiceGrpc

/** Chama o serviço Go sempre com prazo e traduz os códigos gRPC em erro de domínio. */
class NotificadorGrpc(
    canal: ManagedChannel,
    private val prazo: Duration = 2.seconds,
) : Notificador {

    private val log = LoggerFactory.getLogger(NotificadorGrpc::class.java)
    private val stub = NotificacaoServiceGrpc.newBlockingStub(canal)

    override suspend fun avisarNovoAnuncio(anuncio: Anuncio, destinatarios: List<String>): ResultadoNotificacao =
        withContext(Dispatchers.IO) {
            val pedido = EnviarNotificacaoRequest.newBuilder()
                .addAllDestinatarios(destinatarios)
                .setAssunto("Novo ${anuncio.formato} à venda na sua cidade")
                .setMensagem("${anuncio.artista} - ${anuncio.titulo} por R$ ${anuncio.preco}")
                .build()
            try {
                val resposta = stub
                    .withDeadlineAfter(prazo.inWholeMilliseconds, TimeUnit.MILLISECONDS)
                    .enviarNotificacao(pedido)
                ResultadoNotificacao(resposta.enviados, resposta.falhasList)
            } catch (e: StatusRuntimeException) {
                when (e.status.code) {
                    Status.Code.UNAVAILABLE ->
                        log.warn("Serviço de notificações indisponível")
                    Status.Code.DEADLINE_EXCEEDED ->
                        log.warn("Prazo de {} estourou ao chamar o serviço de notificações", prazo)
                    Status.Code.INVALID_ARGUMENT ->
                        log.error("Serviço de notificações rejeitou a entrada ({})", e.status.description)
                    else ->
                        log.error("Falha inesperada no gRPC ({})", e.status)
                }
                throw NotificadorIndisponivel("notificações indisponíveis (${e.status.code})", e)
            }
        }
}
