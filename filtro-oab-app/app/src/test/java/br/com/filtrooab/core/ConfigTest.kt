package br.com.filtrooab.core

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigTest {
    @Test fun senha() {
        val c = Senha.criar(Config(), "4821")
        assertTrue(c.temSenha)
        assertEquals(4, c.senhaTam)
        assertFalse("o número não pode ficar guardado", c.senhaHash!!.contains("4821"))
        assertTrue(Senha.confere(c, "4821"))
        assertFalse(Senha.confere(c, "4822"))
        assertFalse(Senha.confere(c, "48210"))
        // mesmo número, sal diferente -> hash diferente
        assertNotEquals(c.senhaHash, Senha.criar(Config(), "4821").senhaHash)
        val sem = Senha.remover(c.copy(digital = true))
        assertFalse(sem.temSenha); assertFalse(sem.digital)
        assertFalse(Senha.valida("123")); assertFalse(Senha.valida("1234567")); assertFalse(Senha.valida("12a4"))
        assertTrue(Senha.valida("123456"))
    }

    @Test fun configSalvaEVolta() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val c = Senha.criar(Config(), "123456").copy(digital = true, bloqueio = Bloqueio.NA_HORA, whatsApp = AppWhats.BUSINESS, mensagem = "Oi {primeiro}", tema = Tema.ESCURO, ocultarTela = true)
        val volta = json.decodeFromString(Config.serializer(), json.encodeToString(Config.serializer(), c))
        assertEquals(c, volta)
        assertTrue(Senha.confere(volta, "123456"))
        // arquivo antigo/vazio continua abrindo
        assertEquals(Config(), json.decodeFromString(Config.serializer(), "{}"))
    }

    @Test fun mensagemPronta() {
        assertEquals("Olá, Maria! Tudo bem?", MensagemPronta.montar("Olá, {primeiro}! Tudo bem?", "MARIA DA SILVA SOUZA"))
        assertEquals("Prezado(a) Maria da Silva Souza,", MensagemPronta.montar("Prezado(a) {nome},", "MARIA DA SILVA SOUZA"))
        assertEquals("Olá! Tudo bem?", MensagemPronta.montar("Olá {primeiro}! Tudo bem?", null))
        assertEquals("", MensagemPronta.montar("  ", "JOAO"))
    }
}
