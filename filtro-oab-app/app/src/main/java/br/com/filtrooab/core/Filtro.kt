package br.com.filtrooab.core

/** Um cliente (bloco) e o TXT de onde veio. */
data class Item(val arquivoId: Int, val p: Processo)

enum class Ordem(val rotulo: String) {
    ORIGINAL("Ordem do TXT"),
    VALOR_DESC("Maior valor"),
    VALOR_ASC("Menor valor"),
    INICIO_DESC("Início mais recente"),
    INICIO_ASC("Início mais antigo"),
    ULTMOV_DESC("Movimento mais recente"),
    ULTMOV_ASC("Movimento mais antigo"),
    RENDA_DESC("Maior renda"),
    RENDA_ASC("Menor renda"),
    IDADE_DESC("Mais velho"),
    IDADE_ASC("Mais novo"),
    NOME_AZ("Nome A–Z"),
    NOME_ZA("Nome Z–A"),
    TELEFONES_DESC("Mais telefones"),
    STATUS("Por status"),
}

enum class Tri(val rotulo: String) { TANTO_FAZ("Tanto faz"), SIM("Sim"), NAO("Não") }

enum class Operador(val rotulo: String) {
    CONTEM("contém"), NAO_CONTEM("não contém"), IGUAL("é igual a"), PREENCHIDO("está preenchido"), VAZIO("está vazio"),
}

/** Regra livre sobre qualquer categoria do TXT. campo = "PROCESSO › CLASSE", "ATIVO › RENDA"... */
data class Regra(val campo: String, val operador: Operador, val texto: String = "")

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
    val regras: List<Regra> = emptyList(),
    val ordem: Ordem = Ordem.ORIGINAL,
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
        ).count { it } + regras.size

    val vazio get() = this.copy(ordem = Ordem.ORIGINAL) == Filtro()
}

object Filtragem {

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
                tri(f.comRenda, p.renda != null) &&
                tri(f.comIdade, p.idade != null) &&
                f.regras.all { regraOk(p, it) }
        }
    }

    fun aplicar(itens: List<Item>, f: Filtro): List<Item> {
        val base = semStatus(itens, f).let { l -> if (f.status.isEmpty()) l else l.filter { it.p.status in f.status } }
        return ordenar(base, f.ordem)
    }

    fun ordenar(l: List<Item>, o: Ordem): List<Item> {
        // nulos sempre no fim
        fun <T : Comparable<T>> asc(sel: (Processo) -> T?) =
            l.sortedWith(compareBy<Item> { sel(it.p) == null }.thenBy { sel(it.p) })
        fun <T : Comparable<T>> desc(sel: (Processo) -> T?) =
            l.sortedWith(compareBy<Item> { sel(it.p) == null }.thenByDescending { sel(it.p) })
        return when (o) {
            Ordem.ORIGINAL -> l.sortedWith(compareBy({ it.arquivoId }, { it.p.idx }))
            Ordem.VALOR_DESC -> desc { it.valor }
            Ordem.VALOR_ASC -> asc { it.valor }
            Ordem.INICIO_DESC -> desc { it.dataInicio }
            Ordem.INICIO_ASC -> asc { it.dataInicio }
            Ordem.ULTMOV_DESC -> desc { it.dataUltMov }
            Ordem.ULTMOV_ASC -> asc { it.dataUltMov }
            Ordem.RENDA_DESC -> desc { it.renda }
            Ordem.RENDA_ASC -> asc { it.renda }
            Ordem.IDADE_DESC -> desc { it.idade }
            Ordem.IDADE_ASC -> asc { it.idade }
            Ordem.NOME_AZ -> asc { Conv.busca(it.clienteNome) }
            Ordem.NOME_ZA -> desc { Conv.busca(it.clienteNome) }
            Ordem.TELEFONES_DESC -> l.sortedByDescending { it.p.telefones.size }
            Ordem.STATUS -> l.sortedBy { it.p.status.ordinal }
        }
    }
}
