package br.com.filtrooab

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.filtrooab.core.ArquivoTxt
import br.com.filtrooab.core.Config
import br.com.filtrooab.core.Senha
import br.com.filtrooab.core.Filtro
import br.com.filtrooab.core.Item
import br.com.filtrooab.core.DIAS_LIXEIRA
import br.com.filtrooab.core.venceu
import br.com.filtrooab.core.Processo
import br.com.filtrooab.core.Status
import br.com.filtrooab.core.TxtParser
import br.com.filtrooab.data.Repositorio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets

sealed interface Tela {
    data object Inicio : Tela
    /** arquivoId = null -> todos os clientes de todos os TXT */
    data class Lista(val arquivoId: Int?) : Tela
    /** [seq] = ordem das fichas para as setas/deslize, congelada quando a ficha foi aberta. */
    data class Detalhe(
        val arquivoId: Int, val idx: Int,
        val seq: List<Pair<Int, Int>> = emptyList(),
        /** Lista de onde veio, para respeitar o filtro dela (null = não veio de lista filtrada). */
        val origem: Origem? = null,
    ) : Tela

    /** arquivoId = null -> lista "Todos". */
    data class Origem(val arquivoId: Int?)
    data object Lixeira : Tela
    data object Arquivados : Tela
    data object Ajustes : Tela
}

/** Abas da barra de baixo. */
enum class Aba { INICIO, CLIENTES, ARQUIVADOS, LIXEIRA, AJUSTES }

enum class OrdemArquivos(val rotulo: String) {
    RECENTES("Mais recentes"), ANTIGOS("Mais antigos"), MAIS_CLIENTES("Mais clientes"),
    MENOS_CLIENTES("Menos clientes"), ADVOGADO("Advogado A–Z"), MAIOR_VALOR("Maior valor"), MAIS_PENDENTES("Mais pendentes"), NOME("Nome A–Z"),
}

@OptIn(ExperimentalCoroutinesApi::class)
class AppVM(app: Application) : AndroidViewModel(app) {
    private val repo = Repositorio(app.filesDir)
    private val escrita = Dispatchers.IO.limitedParallelism(1)

    val arquivos = mutableStateListOf<ArquivoTxt>()
    var carregando by mutableStateOf(true)
    val pilha = mutableStateListOf<Tela>(Tela.Inicio)
    val filtros = mutableStateMapOf<Int, Filtro>()          // -1 = todos
    var ordemArquivos by mutableStateOf(OrdemArquivos.RECENTES)
    var buscaArquivos by mutableStateOf("")

    /** TXTs lidos esperando a escolha "salvar no aparelho" ou "só visualizar". */
    val pendentes = mutableStateListOf<ArquivoTxt>()
    var aviso by mutableStateOf<String?>(null)

    // ---------- ajustes e bloqueio ----------
    /** Lido na hora (arquivo pequeno) para a tela de senha aparecer antes de qualquer dado. */
    var config by mutableStateOf(repo.carregarConfig())
        private set
    var bloqueado by mutableStateOf(config.temSenha)
    private var saiuEm: Long? = null
    /** Liga antes de abrir o seletor de arquivo, para não pedir senha ao voltar dele. */
    var ignorarProximaSaida = false
    var errosSenha by mutableStateOf(0)
    var esperarAte by mutableStateOf(0L)
    var tamanhoDados by mutableStateOf(0L)
    /** Tutorial aparece sozinho só até ser visto uma vez; Ajustes pode abrir de novo. */
    var mostrarTutorial by mutableStateOf(!config.tutorialVisto)

    fun fecharTutorial() {
        mostrarTutorial = false
        if (!config.tutorialVisto) mudarConfig { it.copy(tutorialVisto = true) }
    }

    fun mudarConfig(f: (Config) -> Config) {
        val nova = f(config)
        config = nova
        viewModelScope.launch(escrita) { repo.salvarConfig(nova) }
    }

    /** O app foi para o fundo (agora = SystemClock.elapsedRealtime). */
    fun saiu(agora: Long) {
        if (ignorarProximaSaida) { ignorarProximaSaida = false; saiuEm = null; return }
        saiuEm = agora
    }

    fun voltou(agora: Long) {
        val s = saiuEm ?: return
        saiuEm = null
        if (config.temSenha && agora - s >= config.bloqueio.segundos * 1000L) bloqueado = true
    }

    /** Tenta desbloquear com a senha. Depois de 5 erros, espera 30 s. */
    fun tentarSenha(pin: String, agora: Long): Boolean {
        if (agora < esperarAte) return false
        return if (Senha.confere(config, pin)) {
            errosSenha = 0; bloqueado = false; true
        } else {
            errosSenha++
            if (errosSenha % 5 == 0) esperarAte = agora + 30_000
            false
        }
    }

    fun desbloquearDigital() { errosSenha = 0; bloqueado = false }

    fun calcularTamanho() {
        viewModelScope.launch { tamanhoDados = withContext(Dispatchers.IO) { repo.tamanho() } }
    }

    /** Apaga todos os TXT e filtros do aparelho (os ajustes continuam). */
    fun apagarTudo() {
        arquivos.clear(); filtros.clear(); pendentes.clear()
        pilha.clear(); pilha.add(Tela.Inicio); pilha.add(Tela.Ajustes)
        viewModelScope.launch(escrita) { repo.apagarDados(); tamanhoDados = 0 }
    }

    // ---------- fichas: sequência das setas / deslize ----------
    /**
     * Abre uma ficha guardando a ordem da lista de onde veio.
     * Mudar a situação (Já foi, Fechado...) NÃO tira a ficha da sequência,
     * então as setas e o deslize continuam funcionando.
     */
    fun abrirFicha(sequencia: List<Pair<Int, Int>>, alvo: Pair<Int, Int>, origem: Tela.Origem? = null) {
        abrir(Tela.Detalhe(alvo.first, alvo.second, if (alvo in sequencia) sequencia else listOf(alvo), origem))
    }

    /** Filtro que vale para a ficha: o da lista de onde ela foi aberta. */
    fun filtroDaFicha(t: Tela.Detalhe): Filtro? = t.origem?.let { filtro(it.arquivoId) }

    /** Sequência usada na ficha: a congelada (sem as que foram para a lixeira), ou os clientes do TXT. */
    fun sequenciaPara(t: Tela.Detalhe): List<Pair<Int, Int>> {
        val existe = { k: Pair<Int, Int> -> arquivo(k.first)?.processos?.any { it.idx == k.second && it.excluidoEm == null } == true }
        val seq = t.seq.filter(existe)
        if ((t.arquivoId to t.idx) in seq) return seq
        return arquivo(t.arquivoId)?.clientes?.map { t.arquivoId to it.idx }.orEmpty()
    }

    // ---------- mesma pessoa (CPF) em vários processos ----------
    /**
     * CPF -> processos dessa pessoa nos TXTs ATIVOS.
     * Fica de fora: processo na lixeira, TXT na lixeira e TXT arquivado.
     */
    private val indiceCpf: Map<String, List<Item>> by androidx.compose.runtime.derivedStateOf {
        val m = HashMap<String, MutableList<Item>>()
        ativos().forEach { a ->
            a.clientes.forEach { p -> p.cpfsCliente.forEach { c -> m.getOrPut(c) { mutableListOf() } += Item(a.id, p) } }
        }
        m
    }

    /**
     * Todos os processos da(s) pessoa(s) desta ficha (pelo CPF), começando por ela.
     * O mesmo número de processo em dois TXTs conta uma vez só.
     */
    /** Processos da pessoa divididos pelo filtro da lista de onde veio. */
    data class ProcessosCliente(
        /** A ficha atual (sempre a primeira) + os que passam no filtro. Esses vão no {processos}. */
        val dentro: List<Item>,
        /** Os que existem, mas não passam no filtro atual (aparecem recolhidos, não vão na mensagem). */
        val fora: List<Item>,
    )

    fun processosDoCliente(arquivoId: Int, p: Processo, filtro: Filtro?): ProcessosCliente {
        val todos = processosDoCliente(arquivoId, p)
        if (filtro == null || filtro.vazio) return ProcessosCliente(todos, emptyList())
        val passam = br.com.filtrooab.core.Filtragem.correspondem(todos.drop(1), filtro).map { it.arquivoId to it.p.idx }.toSet()
        val (d, f) = todos.drop(1).partition { (it.arquivoId to it.p.idx) in passam }
        return ProcessosCliente(listOf(todos.first()) + d, f)
    }

    fun processosDoCliente(arquivoId: Int, p: Processo): List<Item> {
        if (p.cpfsCliente.isEmpty()) return listOf(Item(arquivoId, p))
        val outros = p.cpfsCliente.flatMap { indiceCpf[it].orEmpty() }
            .filter { !(it.arquivoId == arquivoId && it.p.idx == p.idx) }
            .distinctBy { it.arquivoId to it.p.idx }
            .distinctBy { it.p.numero.ifBlank { "${it.arquivoId}-${it.p.idx}" } }
            .filter { it.p.numero.isBlank() || it.p.numero != p.numero }
            .sortedByDescending { it.p.valor ?: 0.0 }
        return listOf(Item(arquivoId, p)) + outros
    }

    // ---------- telefones da ficha ----------
    /** Adiciona um número na ficha. Devolve o motivo se não der. */
    fun adicionarTelefone(arquivoId: Int, idx: Int, digitado: String): String? {
        val n = br.com.filtrooab.core.Conv.normalizarTelefone(digitado) ?: return "Número inválido. Use DDD + número, ex.: (11) 98888-7777"
        val p = arquivo(arquivoId)?.processos?.firstOrNull { it.idx == idx } ?: return "Ficha não encontrada"
        if (n in p.telefones) return "Esse número já está na ficha"
        alterarProcesso(arquivoId, idx) {
            it.copy(telefonesExtras = it.telefonesExtras + n, telefonesDesatualizados = it.telefonesDesatualizados - n)
        }
        return null
    }

    fun removerTelefoneExtra(arquivoId: Int, idx: Int, fone: String) =
        alterarProcesso(arquivoId, idx) { it.copy(telefonesExtras = it.telefonesExtras - fone) }

    fun marcarDesatualizado(arquivoId: Int, idx: Int, fone: String, sim: Boolean) =
        alterarProcesso(arquivoId, idx) {
            it.copy(telefonesDesatualizados = if (sim) (it.telefonesDesatualizados + fone).distinct() else it.telefonesDesatualizados - fone)
        }

    // ---------- abas ----------
    val abaAtual: Aba? get() = when (val t = telaAtual) {
        Tela.Inicio -> Aba.INICIO
        is Tela.Lista -> if (t.arquivoId == null && pilha.size <= 2) Aba.CLIENTES else null
        Tela.Arquivados -> if (pilha.size <= 2) Aba.ARQUIVADOS else null
        Tela.Lixeira -> if (pilha.size <= 2) Aba.LIXEIRA else null
        Tela.Ajustes -> Aba.AJUSTES
        else -> null
    }
    /** A barra de baixo aparece só nas telas principais. */
    val mostrarBarra get() = abaAtual != null

    fun irPara(a: Aba) {
        pilha.clear(); pilha.add(Tela.Inicio)
        when (a) {
            Aba.INICIO -> {}
            Aba.CLIENTES -> pilha.add(Tela.Lista(null))
            Aba.ARQUIVADOS -> pilha.add(Tela.Arquivados)
            Aba.LIXEIRA -> pilha.add(Tela.Lixeira)
            Aba.AJUSTES -> pilha.add(Tela.Ajustes)
        }
    }

    init {
        viewModelScope.launch {
            val salvos = withContext(Dispatchers.IO) { repo.carregarFiltros() }
            // A situação agora é uma por vez: filtro antigo com várias marcadas volta para "Todos".
            filtros.putAll(salvos.mapValues { (_, f) -> if (f.status.size > 1) f.copy(status = emptySet()) else f })
            val l = withContext(Dispatchers.IO) { repo.carregarTodos() }
            arquivos.addAll(l)
            carregando = false
            limparLixeiraVencida()
        }
    }

    val telaAtual: Tela get() = pilha.last()
    fun abrir(t: Tela) { pilha.add(t) }
    fun voltar(): Boolean = if (pilha.size > 1) { pilha.removeAt(pilha.lastIndex); true } else false

    fun arquivo(id: Int) = arquivos.firstOrNull { it.id == id }

    fun itens(arquivoId: Int?): List<Item> =
        if (arquivoId == null) ativos().flatMap { a -> a.clientes.map { Item(a.id, it) } }
        else arquivo(arquivoId)?.let { a -> a.clientes.map { Item(a.id, it) } }.orEmpty()

    /** TXTs fora da lixeira e não arquivados. */
    fun ativos() = arquivos.filter { it.excluidoEm == null && !it.arquivado }
    fun arquivados() = arquivos.filter { it.excluidoEm == null && it.arquivado }
    fun txtsNaLixeira() = arquivos.filter { it.excluidoEm != null }
    fun clientesNaLixeira(): List<Item> =
        arquivos.filter { it.excluidoEm == null }.flatMap { a -> a.naLixeira.map { Item(a.id, it) } }
    fun totalNaLixeira() = txtsNaLixeira().size + clientesNaLixeira().size

    fun filtro(arquivoId: Int?) = filtros[arquivoId ?: -1] ?: Filtro()
    private var salvarFiltrosJob: kotlinx.coroutines.Job? = null

    /** Muda o filtro e guarda no aparelho (continua lá depois de fechar o app). */
    fun setFiltro(arquivoId: Int?, f: Filtro) {
        filtros[arquivoId ?: -1] = f
        persistirFiltros()
    }

    private fun persistirFiltros() {
        salvarFiltrosJob?.cancel()
        salvarFiltrosJob = viewModelScope.launch {
            kotlinx.coroutines.delay(400)
            val copia = filtros.toMap()
            withContext(escrita) { repo.salvarFiltros(copia) }
        }
    }

    /** Em quais outros TXT o mesmo número de processo aparece. */
    fun repetidoEm(numero: String, exceto: Int): List<ArquivoTxt> =
        if (numero.isBlank()) emptyList()
        else arquivos.filter { a -> a.id != exceto && a.excluidoEm == null && a.clientes.any { it.numero == numero } }

    // ---------- importação ----------

    fun importar(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            for (u in uris) {
                try {
                    val (nome, texto) = withContext(Dispatchers.IO) { ler(u) }
                    val r = withContext(Dispatchers.Default) { TxtParser.parse(texto) }
                    if (r.processos.isEmpty()) {
                        aviso = "\"$nome\": nenhum bloco de PROCESSO encontrado."
                        continue
                    }
                    val id = withContext(Dispatchers.IO) { repo.novoId() }
                    pendentes += ArquivoTxt(
                        id = id, nomeArquivo = nome, importadoEm = System.currentTimeMillis(),
                        cabecalho = r.cabecalho, processos = r.processos, salvo = false,
                    )
                } catch (e: Exception) {
                    aviso = "Não consegui ler o arquivo: ${e.message ?: e.javaClass.simpleName}"
                }
            }
        }
    }

    fun confirmarImportacao(a: ArquivoTxt, salvar: Boolean, advogado: String) {
        pendentes.remove(a)
        val novo = a.copy(salvo = salvar, advogadoInformado = advogado.trim())
        arquivos.add(0, novo)
        if (salvar) viewModelScope.launch(escrita) { repo.salvar(novo) }
        abrir(Tela.Lista(novo.id))
    }

    fun descartarImportacao(a: ArquivoTxt) { pendentes.remove(a) }

    private fun ler(u: Uri): Pair<String, String> {
        val cr = getApplication<Application>().contentResolver
        var nome = "arquivo.txt"
        cr.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0)?.let { nome = it }
        }
        val bytes = cr.openInputStream(u)?.use { it.readBytes() } ?: error("arquivo vazio")
        val texto = try {
            StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: CharacterCodingException) {
            String(bytes, charset("windows-1252"))
        }
        return nome to texto
    }

    // ---------- alterações ----------

    private fun trocar(novo: ArquivoTxt) {
        val i = arquivos.indexOfFirst { it.id == novo.id }
        if (i < 0) return
        arquivos[i] = novo
        if (novo.salvo) viewModelScope.launch(escrita) { repo.salvar(novo) }
    }

    fun alterarProcessos(arquivoId: Int, idxs: Set<Int>, f: (Processo) -> Processo) {
        val a = arquivo(arquivoId) ?: return
        trocar(a.copy(processos = a.processos.map { if (it.idx in idxs) f(it) else it }))
    }

    fun alterarProcesso(arquivoId: Int, idx: Int, f: (Processo) -> Processo) =
        alterarProcessos(arquivoId, setOf(idx), f)

    fun marcar(itens: Collection<Pair<Int, Int>>, s: Status) {
        val agora = System.currentTimeMillis()
        itens.groupBy({ it.first }, { it.second }).forEach { (arq, idxs) ->
            alterarProcessos(arq, idxs.toSet()) { it.copy(status = s, statusEm = agora) }
        }
    }

    fun salvarNoAparelho(id: Int) {
        val a = arquivo(id) ?: return
        trocar(a.copy(salvo = true))
        aviso = "${a.codigo} salvo neste aparelho."
    }

    fun renomear(id: Int, nome: String) {
        val a = arquivo(id) ?: return
        trocar(a.copy(apelido = nome.trim()))
    }

    fun definirAdvogado(id: Int, nome: String) {
        val a = arquivo(id) ?: return
        trocar(a.copy(advogadoInformado = nome.trim()))
    }

    fun arquivar(id: Int, sim: Boolean) {
        val a = arquivo(id) ?: return
        trocar(a.copy(arquivado = sim))
        aviso = if (sim) "${a.codigo} arquivado." else "${a.codigo} voltou para a lista."
    }

    // ---------- lixeira (30 dias) ----------

    /** Manda clientes para a lixeira. */
    fun paraLixeira(itens: Collection<Pair<Int, Int>>) {
        if (itens.isEmpty()) return
        val agora = System.currentTimeMillis()
        itens.groupBy({ it.first }, { it.second }).forEach { (arq, idxs) ->
            alterarProcessos(arq, idxs.toSet()) { it.copy(excluidoEm = agora) }
        }
        aviso = "${itens.size} cliente(s) foram para a lixeira (ficam lá $DIAS_LIXEIRA dias)."
    }

    fun restaurarClientes(itens: Collection<Pair<Int, Int>>) {
        itens.groupBy({ it.first }, { it.second }).forEach { (arq, idxs) ->
            alterarProcessos(arq, idxs.toSet()) { it.copy(excluidoEm = null) }
        }
    }

    fun apagarClientesDeVez(itens: Collection<Pair<Int, Int>>) {
        itens.groupBy({ it.first }, { it.second }).forEach { (arq, idxs) ->
            val a = arquivo(arq) ?: return@forEach
            val s = idxs.toSet()
            trocar(a.copy(processos = a.processos.filterNot { it.idx in s }))
        }
    }

    /** Manda o TXT inteiro para a lixeira. */
    fun excluir(id: Int) {
        val a = arquivo(id) ?: return
        trocar(a.copy(excluidoEm = System.currentTimeMillis()))
        pilha.removeAll { (it is Tela.Lista && it.arquivoId == id) || (it is Tela.Detalhe && it.arquivoId == id) }
        if (pilha.isEmpty()) pilha.add(Tela.Inicio)
        aviso = "${a.codigo} foi para a lixeira (fica lá $DIAS_LIXEIRA dias)."
    }

    fun restaurarTxt(id: Int) {
        val a = arquivo(id) ?: return
        trocar(a.copy(excluidoEm = null))
    }

    fun esvaziarLixeira() {
        txtsNaLixeira().forEach { apagarTxtDeVez(it.id) }
        apagarClientesDeVez(clientesNaLixeira().map { it.arquivoId to it.p.idx })
    }

    private fun limparLixeiraVencida() {
        txtsNaLixeira().filter { venceu(it.excluidoEm!!) }.forEach { apagarTxtDeVez(it.id) }
        apagarClientesDeVez(clientesNaLixeira().filter { venceu(it.p.excluidoEm!!) }.map { it.arquivoId to it.p.idx })
    }

    fun apagarTxtDeVez(id: Int) {
        arquivos.removeAll { it.id == id }
        filtros.remove(id)
        persistirFiltros()
        pilha.removeAll { (it is Tela.Lista && it.arquivoId == id) || (it is Tela.Detalhe && it.arquivoId == id) }
        if (pilha.isEmpty()) pilha.add(Tela.Inicio)
        viewModelScope.launch(escrita) { repo.excluir(id) }
    }

    /** Clientes deste TXT cujo telefone bate com a busca da tela inicial. */
    fun telefonesAchados(a: ArquivoTxt): List<Pair<br.com.filtrooab.core.Processo, String>> {
        val d = br.com.filtrooab.core.BuscaTelefone.digitos(buscaArquivos) ?: return emptyList()
        return br.com.filtrooab.core.BuscaTelefone.achar(a.clientes, d)
    }

    fun arquivosOrdenados(): List<ArquivoTxt> {
        val q = br.com.filtrooab.core.Conv.busca(buscaArquivos.trim())
        val fonte = ativos()
        val fone = br.com.filtrooab.core.BuscaTelefone.digitos(buscaArquivos)
        val base = if (q.isEmpty()) fonte else fonte.filter {
            br.com.filtrooab.core.Conv.busca("${it.codigo} ${it.titulo} ${it.oab} ${it.advogado} ${it.nomeArquivo}").contains(q) ||
                (fone != null && br.com.filtrooab.core.BuscaTelefone.achar(it.clientes, fone).isNotEmpty())
        }
        return when (ordemArquivos) {
            OrdemArquivos.RECENTES -> base.sortedByDescending { it.importadoEm }
            OrdemArquivos.ANTIGOS -> base.sortedBy { it.importadoEm }
            OrdemArquivos.MAIS_CLIENTES -> base.sortedByDescending { it.clientes.size }
            OrdemArquivos.MENOS_CLIENTES -> base.sortedBy { it.clientes.size }
            OrdemArquivos.MAIOR_VALOR -> base.sortedByDescending { it.valorTotal }
            OrdemArquivos.MAIS_PENDENTES -> base.sortedByDescending { a -> a.clientes.count { it.status == Status.PENDENTE } }
            OrdemArquivos.ADVOGADO -> base.sortedBy { br.com.filtrooab.core.Conv.busca(it.advogado) }
            OrdemArquivos.NOME -> base.sortedBy { br.com.filtrooab.core.Conv.busca(it.titulo) }
        }
    }
}
