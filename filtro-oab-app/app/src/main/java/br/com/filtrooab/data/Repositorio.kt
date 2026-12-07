package br.com.filtrooab.data

import br.com.filtrooab.core.ArquivoTxt
import br.com.filtrooab.core.Config
import br.com.filtrooab.core.Filtro
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.io.File

/** Guarda cada TXT como um arquivo JSON na memória interna do app (só este aparelho). */
class Repositorio(base: File) {
    private val dir = File(base, "txts").apply { mkdirs() }
    private val meta = File(base, "proximo_id")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun carregarTodos(): List<ArquivoTxt> =
        dir.listFiles { f -> f.extension == "json" }.orEmpty().mapNotNull { f ->
            try { json.decodeFromString(ArquivoTxt.serializer(), f.readText()) } catch (_: Exception) { null }
        }.sortedByDescending { it.importadoEm }

    fun salvar(a: ArquivoTxt) {
        val tmp = File(dir, "${a.id}.json.tmp")
        tmp.writeText(json.encodeToString(ArquivoTxt.serializer(), a.copy(salvo = true)))
        tmp.renameTo(File(dir, "${a.id}.json"))
    }

    fun excluir(id: Int) {
        File(dir, "$id.json").delete()
    }

    // ---------- filtros de cada TXT (-1 = "Todos") ----------
    private val arqFiltros = File(base, "filtros.json")
    private val serFiltros = MapSerializer(Int.serializer(), Filtro.serializer())

    fun carregarFiltros(): Map<Int, Filtro> =
        try { if (arqFiltros.exists()) json.decodeFromString(serFiltros, arqFiltros.readText()) else emptyMap() }
        catch (_: Exception) { emptyMap() }

    fun salvarFiltros(m: Map<Int, Filtro>) {
        val tmp = File(arqFiltros.parentFile, "filtros.json.tmp")
        tmp.writeText(json.encodeToString(serFiltros, m))
        tmp.renameTo(arqFiltros)
    }

    // ---------- ajustes (senha, WhatsApp, tema...) ----------
    private val arqConfig = File(base, "config.json")

    fun carregarConfig(): Config =
        try { if (arqConfig.exists()) json.decodeFromString(Config.serializer(), arqConfig.readText()) else Config() }
        catch (_: Exception) { Config() }

    fun salvarConfig(c: Config) {
        val tmp = File(arqConfig.parentFile, "config.json.tmp")
        tmp.writeText(json.encodeToString(Config.serializer(), c))
        tmp.renameTo(arqConfig)
    }

    /** Apaga todos os TXT, filtros e o contador de IDs (mantém os ajustes). */
    fun apagarDados() {
        dir.deleteRecursively(); dir.mkdirs()
        arqFiltros.delete(); meta.delete()
    }

    /** Espaço ocupado pelos dados do app, em bytes. */
    fun tamanho(): Long = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() } +
        (if (arqFiltros.exists()) arqFiltros.length() else 0L)

    @Synchronized
    fun novoId(): Int {
        val existentes = dir.listFiles().orEmpty().mapNotNull { it.name.substringBefore('.').toIntOrNull() }
        val salvo = meta.takeIf { it.exists() }?.readText()?.trim()?.toIntOrNull() ?: 1
        val id = maxOf(salvo, (existentes.maxOrNull() ?: 0) + 1)
        meta.writeText((id + 1).toString())
        return id
    }
}
