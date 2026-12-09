package br.com.filtrooab.core

/** Um cliente (bloco) e o TXT de onde veio. */
data class Item(val arquivoId: Int, val p: Processo)

enum class Grupo { VALOR, INICIO, ULTMOV, RENDA, IDADE, NOME, TELEFONES, STATUS }

/** Critérios de ordenação. Podem ser combinados (um em cima do outro). */
enum class Ordem(val rotulo: String, val grupo: Grupo, val desc: Boolean) {
    VALOR_DESC("Maior valor", Grupo.VALOR, true),
    VALOR_ASC("Menor valor", Grupo.VALOR, false),
    IDADE_DESC("Mais velho", Grupo.IDADE, true),
    IDADE_ASC("Mais novo", Grupo.IDADE, false),
    RENDA_DESC("Maior renda", Grupo.RENDA, true),
    RENDA_ASC("Menor renda", Grupo.RENDA, false),
    INICIO_DESC("Início mais recente", Grupo.INICIO, true),
    INICIO_ASC("Início mais antigo", Grupo.INICIO, false),
    ULTMOV_DESC("Movimento mais recente", Grupo.ULTMOV, true),
    ULTMOV_ASC("Movimento mais antigo", Grupo.ULTMOV, false),
    TELEFONES_DESC("Mais telefones", Grupo.TELEFONES, true),
    NOME_AZ("Nome A–Z", Grupo.NOME, false),
    NOME_ZA("Nome Z–A", Grupo.NOME, true),
    STATUS("Por status", Grupo.STATUS, false),
}

/** Como juntar vários critérios de ordenação. */
enum class ModoOrdem(val rotulo: String, val explicacao: String) {
    EQUILIBRIO(
        "Somar pontos",
        "Cada critério dá pontos ao cliente e eles são somados. Quem vai bem em todos os critérios aparece primeiro.",
    ),
    PRIORIDADE(
        "1º, 2º, 3º…",
        "Ordena pelo 1º critério. O 2º só desempata quem ficou igual no 1º, e assim por diante.",
    ),
}

enum class Tri(val rotulo: String) { TANTO_FAZ("Tanto faz"), SIM("Sim"), NAO("Não") }

enum class Operador(val rotulo: String) {
    CONTEM("contém"), NAO_CONTEM("não contém"), IGUAL("é igual a"), PREENCHIDO("está preenchido"), VAZIO("está vazio"),
}

/** Regra livre sobre qualquer categoria do TXT. campo = "PROCESSO › CLASSE", "ATIVO › RENDA"... */
@kotlinx.serialization.Serializable
data class Regra(val campo: String, val operador: Operador, val texto: String = "")

@kotlinx.serialization.Serializable
data class Filtro(
    val texto: String = "",
    val status: Set<Status> = emptySet(),
    val favoritos: Boolean = false,
    val valorMin: Double? = null,
    val valorMax: Double? = null,
    val rendaMin: Double? = null,
    val rendaMax: Double? = null,
    val idadeMin: Int? = null,
    val idadeMax: Int? = null,
    val inicioDe: Long? = null,
    val inicioAte: Long? = null,
    val ultMovDe: Long? = null,
    val ultMovAte: Long? = null,
    val tribunais: Set<String> = emptySet(),
    val classes: Set<String> = emptySet(),
    val assuntos: Set<String> = emptySet(),
    val orgaos: Set<String> = emptySet(),
    val comTelefone: Tri = Tri.TANTO_FAZ,
    val comRenda: Tri = Tri.TANTO_FAZ,
    val comIdade: Tri = Tri.TANTO_FAZ,
    val comAdvogado: Tri = Tri.TANTO_FAZ,
    /** Chaves (CPF ou nome) dos advogados escolhidos. */
    val advogados: Set<String> = emptySet(),
    val regras: List<Regra> = emptyList(),
    val ordens: List<Ordem> = emptyList(),
    val modoOrdem: ModoOrdem = ModoOrdem.EQUILIBRIO,
    /** Mostra uma ficha só por pessoa (mesmo CPF), com os outros processos dentro dela. */
    val juntarCpf: Boolean = false,
) {
    /** Quantos filtros avançados estão ligados (para o selo do botão). */
    val quantos: Int
        get() = listOf(
            valorMin != null || valorMax != null,
            rendaMin != null || rendaMax != null,
            idadeMin != null || idadeMax != null,
            inicioDe != null || inicioAte != null,
            ultMovDe != null || ultMovAte != null,
            tribunais.isNotEmpty(), classes.isNotEmpty(), assuntos.isNotEmpty(), orgaos.isNotEmpty(),
            comTelefone != Tri.TANTO_FAZ, comRenda != Tri.TANTO_FAZ, comIdade != Tri.TANTO_FAZ,
            comAdvogado != Tri.TANTO_FAZ, advogados.isNotEmpty(),
        ).count { it } + regras.size

    val vazio get() = this.copy(ordens = emptyList(), modoOrdem = ModoOrdem.EQUILIBRIO, juntarCpf = false) == Filtro()

    /** Liga/desliga um critério. Ligar "Maior valor" desliga "Menor valor" (mesmo grupo). */
    fun alternarOrdem(o: Ordem): Filtro =
        if (o in ordens) copy(ordens = ordens - o)
        else copy(ordens = ordens.filter { it.grupo != o.grupo } + o)

    val textoOrdem: String
        get() = if (ordens.isEmpty()) "Ordem do TXT" else ordens.joinToString(" + ") { it.rotulo }
}

/**
 * Regras do "filtro de exclusão": o cliente vai para a lixeira se cair em QUALQUER regra marcada.
 * Renda vazia ou 0 conta como "sem renda".
 */
data class Exclusao(
    val semRenda: Boolean = false,
    val rendaAbaixo: Double? = null,
    val rendaAcima: Double? = null,
    val semIdade: Boolean = false,
    val idadeAbaixo: Int? = null,
    val idadeAcima: Int? = null,
    val semTelefone: Boolean = false,
    val comAdvogado: Boolean = false,
    val valorAbaixo: Double? = null,
    val status: Set<Status> = emptySet(),
) {
    val vazia get() = this == Exclusao()

    fun pega(p: Processo): Boolean =
        (semRenda && !p.temRenda) ||
            (rendaAbaixo != null && p.renda != null && p.renda < rendaAbaixo) ||
            (rendaAcima != null && p.renda != null && p.renda > rendaAcima) ||
            (semIdade && p.idade == null) ||
            (idadeAbaixo != null && p.idade != null && p.idade < idadeAbaixo) ||
            (idadeAcima != null && p.idade != null && p.idade > idadeAcima) ||
            (semTelefone && p.telefones.isEmpty()) ||
            (comAdvogado && p.advogadosCliente.isNotEmpty()) ||
            (valorAbaixo != null && (p.valor ?: 0.0) < valorAbaixo) ||
            (p.status in status)
}

object Filtragem {
    /** Quem bate no filtro (sem ordenar). */
    fun correspondem(itens: List<Item>, f: Filtro): List<Item> =
        semStatus(itens, f).let { l -> if (f.status.isEmpty()) l else l.filter { it.p.status in f.status } }

    /**
     * Exclusão com os mesmos filtros da busca avançada.
     * manterSo = false: exclui quem bate. manterSo = true: exclui todo o resto.
     */
    fun paraExcluirPorFiltro(itens: List<Item>, f: Filtro, manterSo: Boolean): List<Item> {
        if (f.vazio) return emptyList()
        val bate = correspondem(itens, f)
        if (!manterSo) return bate
        val ficam = bate.map { it.arquivoId to it.p.idx }.toSet()
        return itens.filter { (it.arquivoId to it.p.idx) !in ficam }
    }

    fun paraExcluir(itens: List<Item>, e: Exclusao): List<Item> =
        if (e.vazia) emptyList() else itens.filter { e.pega(it.p) }


    /** Todas as categorias encontradas, no formato usado pelas regras. */
    fun categorias(itens: List<Item>): List<String> {
        val s = LinkedHashSet<String>()
        for (i in itens) {
            i.p.campos.forEach { s += "PROCESSO › ${it.chave}" }
            i.p.ativo.forEach { pa -> pa.campos.forEach { s += "ATIVO › ${it.chave}" } }
            i.p.passivo.forEach { pa -> pa.campos.forEach { s += "PASSIVO › ${it.chave}" } }
        }
        return s.toList()
    }

    fun valoresDaCategoria(p: Processo, campo: String): List<String> {
        val (onde, chave) = campo.split(" › ", limit = 2).let { it[0] to it.getOrElse(1) { "" } }
        return when (onde) {
            "ATIVO" -> p.ativo.flatMap { it.campos.valores(chave) }
            "PASSIVO" -> p.passivo.flatMap { it.campos.valores(chave) }
            else -> p.campos.valores(chave)
        }
    }

    private fun regraOk(p: Processo, r: Regra): Boolean {
        val vals = valoresDaCategoria(p, r.campo).map(Conv::busca)
        val t = Conv.busca(r.texto.trim())
        return when (r.operador) {
            Operador.PREENCHIDO -> vals.isNotEmpty()
            Operador.VAZIO -> vals.isEmpty()
            Operador.CONTEM -> t.isEmpty() || vals.any { it.contains(t) }
            Operador.NAO_CONTEM -> t.isEmpty() || vals.none { it.contains(t) }
            Operador.IGUAL -> vals.any { it.trim() == t }
        }
    }

    private fun <T : Comparable<T>> dentro(v: T?, min: T?, max: T?): Boolean {
        if (min == null && max == null) return true
        if (v == null) return false
        if (min != null && v < min) return false
        if (max != null && v > max) return false
        return true
    }

    private fun tri(t: Tri, tem: Boolean) = when (t) {
        Tri.TANTO_FAZ -> true
        Tri.SIM -> tem
        Tri.NAO -> !tem
    }

    /** Filtra sem olhar o status (usado para contar quantos há em cada status). */
    fun semStatus(itens: List<Item>, f: Filtro): List<Item> {
        val tokens = Conv.busca(f.texto).split(' ').filter { it.isNotBlank() }
        return itens.filter { (_, p) ->
            (tokens.isEmpty() || tokens.all { p.textoBusca.contains(it) }) &&
                (!f.favoritos || p.favorito) &&
                dentro(p.valor, f.valorMin, f.valorMax) &&
                dentro(p.renda, f.rendaMin, f.rendaMax) &&
                dentro(p.idade, f.idadeMin, f.idadeMax) &&
                dentro(p.dataInicio, f.inicioDe, f.inicioAte) &&
                dentro(p.dataUltMov, f.ultMovDe, f.ultMovAte) &&
                (f.tribunais.isEmpty() || p.tribunal in f.tribunais) &&
                (f.classes.isEmpty() || p.classe in f.classes) &&
                (f.assuntos.isEmpty() || p.assunto in f.assuntos) &&
                (f.orgaos.isEmpty() || p.orgao in f.orgaos) &&
                tri(f.comTelefone, p.telefones.isNotEmpty()) &&
                tri(f.comRenda, p.temRenda) &&
                tri(f.comIdade, p.idade != null) &&
                tri(f.comAdvogado, p.advogadosCliente.isNotEmpty()) &&
                (f.advogados.isEmpty() || p.advogadosCliente.any { it.chave in f.advogados }) &&
                f.regras.all { regraOk(p, it) }
        }
    }

    fun aplicar(itens: List<Item>, f: Filtro): List<Item> {
        val base = semStatus(itens, f).let { l -> if (f.status.isEmpty()) l else l.filter { it.p.status in f.status } }
        return ordenar(base, f.ordens, f.modoOrdem)
    }

    private fun chave(p: Processo, g: Grupo): Comparable<*>? = when (g) {
        Grupo.VALOR -> p.valor
        Grupo.INICIO -> p.dataInicio
        Grupo.ULTMOV -> p.dataUltMov
        Grupo.RENDA -> p.renda
        Grupo.IDADE -> p.idade
        Grupo.NOME -> Conv.busca(p.clienteNome)
        Grupo.TELEFONES -> p.telefones.size
        Grupo.STATUS -> p.status.ordinal
    }

    @Suppress("UNCHECKED_CAST")
    private fun comparar(a: Comparable<*>, b: Comparable<*>) = (a as Comparable<Any>).compareTo(b)

    /** Comparador de um critério: sem valor sempre no fim. */
    private fun comparador(o: Ordem) = Comparator<Item> { x, y ->
        val a = chave(x.p, o.grupo); val b = chave(y.p, o.grupo)
        when {
            a == null && b == null -> 0
            a == null -> 1
            b == null -> -1
            else -> if (o.desc) comparar(b, a) else comparar(a, b)
        }
    }

    private val ORIGINAL = compareBy<Item>({ it.arquivoId }, { it.p.idx })

    fun ordenar(l: List<Item>, ordens: List<Ordem>, modo: ModoOrdem = ModoOrdem.EQUILIBRIO): List<Item> {
        if (ordens.isEmpty()) return l.sortedWith(ORIGINAL)
        val cadeia = ordens.map(::comparador).reduce { acc, c -> acc.then(c) }.then(ORIGINAL)
        if (modo == ModoOrdem.PRIORIDADE || ordens.size == 1) return l.sortedWith(cadeia)

        // Somar pontos: em cada critério o melhor ganha 1, o pior 0 (sem informação = 0).
        val pontos = java.util.IdentityHashMap<Item, Double>()
        for (o in ordens) {
            val distintos = l.mapNotNull { chave(it.p, o.grupo) }.distinct().sortedWith { a, b ->
                if (o.desc) comparar(b, a) else comparar(a, b)
            }
            val pos = distintos.withIndex().associate { it.value to it.index }
            val n = distintos.size
            for (i in l) {
                val k = chave(i.p, o.grupo) ?: continue
                val pt = if (n <= 1) 1.0 else 1.0 - pos.getValue(k).toDouble() / (n - 1)
                pontos[i] = (pontos[i] ?: 0.0) + pt
            }
        }
        return l.sortedWith(compareByDescending<Item> { pontos[it] ?: 0.0 }.then(cadeia))
    }

}

/** Busca por telefone na tela inicial: aceita "(11) 98888-0001", "11988880001", "+55 11 9 8888-0001", "8888-0001"… */
object BuscaTelefone {
    /** Dígitos para procurar, se o texto parece um telefone (só números/símbolos, com 4+ dígitos). */
    fun digitos(q: String): String? {
        val t = q.trim()
        if (t.any { it.isLetter() }) return null
        val d = Conv.soDigitos(t)
        return d.takeIf { it.length >= 4 }
    }

    /** Clientes do TXT com um telefone que contém esses dígitos, e qual telefone foi. */
    fun achar(clientes: List<Processo>, d: String): List<Pair<Processo, String>> =
        clientes.mapNotNull { p -> p.telefones.firstOrNull { it.contains(d) }?.let { p to it } }
}
