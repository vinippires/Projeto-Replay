package replay.banco

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import java.math.BigDecimal
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.testcontainers.containers.PostgreSQLContainer
import replay.adaptadores.banco.RepositorioAnuncioExposed
import replay.adaptadores.banco.RepositorioUsuarioExposed
import replay.adaptadores.banco.conectar
import replay.adaptadores.banco.migrar
import replay.dominio.*

/** Roda contra um PostgreSQL real (Testcontainers), com as migrações Flyway de verdade. */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RepositoriosIntegracaoTest {

    private val postgres = PostgreSQLContainer<Nothing>("postgres:16")
    private lateinit var ds: HikariDataSource
    private val usuarios = RepositorioUsuarioExposed()
    private val anuncios = RepositorioAnuncioExposed()

    @BeforeAll
    fun iniciar() {
        postgres.start()
        ds = HikariDataSource(HikariConfig().apply {
            jdbcUrl = postgres.jdbcUrl
            username = postgres.username
            password = postgres.password
        })
        migrar(ds)
        conectar(ds)
    }

    @AfterAll
    fun parar() {
        ds.close()
        postgres.stop()
    }

    private fun novoUsuario(cidade: String = "Natal") = runBlocking {
        usuarios.criar(Usuario(nome = "Teste", email = "${UUID.randomUUID()}@x.com", cidade = cidade))
    }

    private fun novoAnuncio(usuarioId: Long, titulo: String, formato: Formato = Formato.CD) = runBlocking {
        anuncios.criar(
            Anuncio(
                usuarioId = usuarioId, titulo = titulo, artista = "Artista",
                formato = formato, estado = Estado.USADO, preco = BigDecimal("10.00"),
            ),
        )
    }

    @Test
    fun `cria e busca usuário`() = runBlocking {
        val criado = novoUsuario()
        val achado = usuarios.buscar(criado.id!!)
        assertEquals(criado.email, achado?.email)
        assertNull(usuarios.buscar(-1))
    }

    @Test
    fun `e-mail repetido vira Conflito`() {
        val u = novoUsuario()
        assertFailsWith<Conflito> {
            runBlocking { usuarios.criar(Usuario(nome = "Outro", email = u.email, cidade = "Natal")) }
        }
    }

    @Test
    fun `lista usuários por cidade`() = runBlocking {
        val cidade = "Cidade-${UUID.randomUUID()}"
        novoUsuario(cidade)
        novoUsuario(cidade)
        val pagina = usuarios.listar(cidade, 0, 10)
        assertEquals(2, pagina.total)
        assertEquals(2, pagina.itens.size)
    }

    @Test
    fun `pagina e filtra anúncios no SQL`() = runBlocking {
        val dono = novoUsuario()
        repeat(5) { i ->
            novoAnuncio(dono.id!!, "Disco $i", if (i % 2 == 0) Formato.CD else Formato.DVD)
        }

        val primeira = anuncios.listar(FiltroAnuncio(usuarioId = dono.id), 0, 2)
        assertEquals(5, primeira.total)
        assertEquals(2, primeira.itens.size)

        val ultima = anuncios.listar(FiltroAnuncio(usuarioId = dono.id), 2, 2)
        assertEquals(1, ultima.itens.size)

        assertEquals(3, anuncios.listar(FiltroAnuncio(usuarioId = dono.id, formato = Formato.CD), 0, 10).total)
        assertEquals(1, anuncios.listar(FiltroAnuncio(usuarioId = dono.id, titulo = "disco 3"), 0, 10).total)
    }

    @Test
    fun `atualiza o status do anúncio`() = runBlocking {
        val dono = novoUsuario()
        val a = novoAnuncio(dono.id!!, "Nevermind")
        anuncios.atualizar(a.copy(status = StatusAnuncio.NEGOCIADO))
        assertEquals(StatusAnuncio.NEGOCIADO, anuncios.buscar(a.id!!)?.status)
    }

    @Test
    fun `não apaga usuário que ainda tem anúncio, mas apaga depois que o anúncio sai`() = runBlocking {
        val dono = novoUsuario()
        val a = novoAnuncio(dono.id!!, "Abbey Road")

        assertFailsWith<Conflito> { usuarios.remover(dono.id!!) }

        assertEquals(true, anuncios.remover(a.id!!))
        assertEquals(true, usuarios.remover(dono.id!!))
        assertNull(usuarios.buscar(dono.id!!))
    }

    @Test
    fun `anúncio para usuário inexistente viola a chave estrangeira`() {
        assertFailsWith<Conflito> { novoAnuncio(-123, "Fantasma") }
    }

    @Test
    fun `migrações criaram o esquema`() {
        val tabelas = ds.connection.use { c ->
            c.createStatement().use { st ->
                st.executeQuery("select count(*) from information_schema.tables where table_name in ('usuario','anuncio')")
                    .use { rs -> rs.next(); rs.getInt(1) }
            }
        }
        assertNotNull(tabelas)
        assertEquals(2, tabelas)
    }
}
