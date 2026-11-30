package replay.casosdeuso

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import replay.dominio.ErroValidacao
import replay.dominio.NaoEncontrado
import replay.dominio.Usuario

class ServicoUsuarioTest {
    private val servico = ServicoUsuario(RepositorioUsuarioMemoria())

    @Test
    fun `criar normaliza nome, e-mail e cidade`() = runBlocking {
        val u = servico.criar(Usuario(nome = " Ana ", email = " ANA@X.COM ", cidade = " Natal "))
        assertEquals("Ana", u.nome)
        assertEquals("ana@x.com", u.email)
        assertEquals("Natal", u.cidade)
        assertEquals(1L, u.id)
    }

    @Test
    fun `criar rejeita campos vazios e e-mail inválido com o erro de cada campo`() {
        val e = assertFailsWith<ErroValidacao> {
            runBlocking { servico.criar(Usuario(nome = "", email = "x", cidade = "")) }
        }
        assertTrue(e.erros.keys.containsAll(listOf("nome", "email", "cidade")))
    }

    @Test
    fun `buscar usuário inexistente lança NaoEncontrado`() {
        assertFailsWith<NaoEncontrado> { runBlocking { servico.buscar(999) } }
    }

    @Test
    fun `listar valida a paginação`() {
        val e = assertFailsWith<ErroValidacao> { runBlocking { servico.listar(null, 0, 0) } }
        assertTrue("tamanho" in e.erros)
        assertFailsWith<ErroValidacao> { runBlocking { servico.listar(null, -1, 10) } }
        assertFailsWith<ErroValidacao> { runBlocking { servico.listar(null, 0, 101) } }
    }

    @Test
    fun `remover usuário inexistente lança NaoEncontrado`() {
        assertFailsWith<NaoEncontrado> { runBlocking { servico.remover(42) } }
    }
}
