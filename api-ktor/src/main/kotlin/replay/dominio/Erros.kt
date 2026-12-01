package replay.dominio

/** Erros de negócio. A camada HTTP os traduz em status + problem details. */
sealed class ErroDominio(mensagem: String, causa: Throwable? = null) : RuntimeException(mensagem, causa)

class ErroValidacao(val erros: Map<String, String>) : ErroDominio("Dados inválidos")
class NaoEncontrado(mensagem: String) : ErroDominio(mensagem)
class Conflito(mensagem: String) : ErroDominio(mensagem)

/** O serviço de notificações não respondeu a tempo ou está fora do ar. */
class NotificadorIndisponivel(mensagem: String, causa: Throwable? = null) : ErroDominio(mensagem, causa)
