package replay.casosdeuso

import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import replay.dominio.*

class ServicoAnuncioTest {
    private val usuarios = RepositorioUsuarioMemoria()
    private val anuncios = RepositorioAnuncioMemoria()

    // Unconfined executa a notificação na hora, o que deixa o teste determinístico.
    private fun servico(notificador: Notificador) =
        ServicoAnuncio(anuncios, usuarios, notificador, CoroutineScope(Dispatchers.Unconfined))

    private fun dados(preco: String = "35.50") = DadosAnuncio(
        titulo = "Abbey Road", artista = "The Beatles",
        formato = Formato.CD, estado = Estado.USADO, preco = BigDecimal(preco),
    )

    @Test
    fun `criar anúncio avisa só os outros usuários da mesma cidade`() = runBlocking {
        val dono = usuarios.criar(Usuario(nome = "Vini", email = "vini@x.com", cidade = "Natal"))
        usuarios.criar(Usuario(nome = "Ana", email = "ana@x.com", cidade = "Natal"))
        usuarios.criar(Usuario(nome = "Rui", email = "rui@x.com", cidade = "Recife"))
        val espiao = NotificadorEspiao()

        val criado = servico(espiao).criar(dono.id!!, dados())

        assertEquals(1, espiao.chamadas.size)
        assertEquals(criado.id, espiao.chamadas[0].first.id)
        assertEquals(listOf("ana@x.com"), espiao.chamadas[0].second)
    }

    @Test
    fun `a API continua funcionando quando o serviço de notificações falha`() = runBlocking {
        val dono = usuarios.criar(Usuario(nome = "Vini", email = "vini@x.com", cidade = "Natal"))
        usuarios.criar(Usuario(nome = "Ana", email = "ana@x.com", cidade = "Natal"))

        val criado = servico(NotificadorEspiao(falhar = true)).criar(dono.id!!, dados())

        assertEquals("Abbey Road", anuncios.buscar(criado.id!!)?.titulo)
    }

    @Test
    fun `não notifica quando não há outros usuários na cidade`() = runBlocking {
        val dono = usuarios.criar(Usuario(nome = "Vini", email = "vini@x.com", cidade = "Natal"))
        val espiao = NotificadorEspiao()

        servico(espiao).criar(dono.id!!, dados())

        assertEquals(0, espiao.chamadas.size)
    }

    @Test
    fun `criar com usuário inexistente lança NaoEncontrado`() {
        assertFailsWith<NaoEncontrado> { runBlocking { servico(NotificadorNulo).criar(99, dados()) } }
    }

    @Test
    fun `criar rejeita preço negativo e título vazio`() = runBlocking {
        val dono = usuarios.criar(Usuario(nome = "Vini", email = "vini@x.com", cidade = "Natal"))
        val e = assertFailsWith<ErroValidacao> {
            servico(NotificadorNulo).criar(dono.id!!, dados("-1").copy(titulo = ""))
        }
        assertEquals(setOf("titulo", "preco"), e.erros.keys)
    }

    @Test
    fun `atualizar muda o status para NEGOCIADO e arredonda o preço`() = runBlocking {
        val dono = usuarios.criar(Usuario(nome = "Vini", email = "vini@x.com", cidade = "Natal"))
        val s = servico(NotificadorNulo)
        val criado = s.criar(dono.id!!, dados())

        val atualizado = s.atualizar(criado.id!!, dados("40.999").copy(status = StatusAnuncio.NEGOCIADO))

        assertEquals(StatusAnuncio.NEGOCIADO, atualizado.status)
        assertEquals(BigDecimal("41.00"), atualizado.preco)
        assertEquals(dono.id, atualizado.usuarioId)
    }
}
