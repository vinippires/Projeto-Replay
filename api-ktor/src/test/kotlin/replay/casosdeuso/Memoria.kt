package replay.casosdeuso

import replay.dominio.*

/** Repositórios em memória, usados só nos testes unitários. */
class RepositorioUsuarioMemoria : RepositorioUsuario {
    private val dados = linkedMapOf<Long, Usuario>()
    private var seq = 0L

    override suspend fun listar(cidade: String?, pagina: Int, tamanho: Int): Pagina<Usuario> {
        val filtrados = dados.values.filter { cidade == null || it.cidade.equals(cidade, ignoreCase = true) }
        return Pagina(filtrados.drop(pagina * tamanho).take(tamanho), pagina, tamanho, filtrados.size.toLong())
    }

    override suspend fun buscar(id: Long) = dados[id]

    override suspend fun criar(usuario: Usuario): Usuario {
        val novo = usuario.copy(id = ++seq)
        dados[novo.id!!] = novo
        return novo
    }

    override suspend fun atualizar(usuario: Usuario): Usuario? {
        val id = usuario.id ?: return null
        if (id !in dados) return null
        dados[id] = usuario
        return usuario
    }

    override suspend fun remover(id: Long) = dados.remove(id) != null
}

class RepositorioAnuncioMemoria : RepositorioAnuncio {
    private val dados = linkedMapOf<Long, Anuncio>()
    private var seq = 0L

    override suspend fun listar(filtro: FiltroAnuncio, pagina: Int, tamanho: Int): Pagina<Anuncio> {
        val filtrados = dados.values.filter { a ->
            (filtro.formato == null || a.formato == filtro.formato) &&
                (filtro.status == null || a.status == filtro.status) &&
                (filtro.usuarioId == null || a.usuarioId == filtro.usuarioId) &&
                (filtro.titulo == null || a.titulo.contains(filtro.titulo, ignoreCase = true))
        }
        return Pagina(filtrados.drop(pagina * tamanho).take(tamanho), pagina, tamanho, filtrados.size.toLong())
    }

    override suspend fun buscar(id: Long) = dados[id]

    override suspend fun criar(anuncio: Anuncio): Anuncio {
        val novo = anuncio.copy(id = ++seq)
        dados[novo.id!!] = novo
        return novo
    }

    override suspend fun atualizar(anuncio: Anuncio): Anuncio? {
        val id = anuncio.id ?: return null
        if (id !in dados) return null
        dados[id] = anuncio
        return anuncio
    }

    override suspend fun remover(id: Long) = dados.remove(id) != null
}

/** Guarda as chamadas recebidas e pode simular um serviço fora do ar. */
class NotificadorEspiao(private val falhar: Boolean = false) : Notificador {
    val chamadas = mutableListOf<Pair<Anuncio, List<String>>>()

    override suspend fun avisarNovoAnuncio(anuncio: Anuncio, destinatarios: List<String>): ResultadoNotificacao {
        chamadas += anuncio to destinatarios
        if (falhar) throw NotificadorIndisponivel("serviço fora do ar")
        return ResultadoNotificacao(destinatarios.size, emptyList())
    }
}
