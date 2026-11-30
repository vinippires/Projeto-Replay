package replay.dominio

data class ResultadoNotificacao(val enviados: Int, val falhas: List<String>)

/**
 * Porta para avisar usuários sobre um novo anúncio. Quem implementa lança
 * [NotificadorIndisponivel] quando não consegue falar com o serviço externo.
 */
interface Notificador {
    suspend fun avisarNovoAnuncio(anuncio: Anuncio, destinatarios: List<String>): ResultadoNotificacao
}

/** Usado quando não há serviço de notificações configurado. */
object NotificadorNulo : Notificador {
    override suspend fun avisarNovoAnuncio(anuncio: Anuncio, destinatarios: List<String>) =
        ResultadoNotificacao(0, emptyList())
}
