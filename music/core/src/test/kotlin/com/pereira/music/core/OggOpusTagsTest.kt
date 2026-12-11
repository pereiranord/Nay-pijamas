package com.pereira.music.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class OggOpusTagsTest {
    private val fixture: ByteArray = javaClass.getResourceAsStream("/sine.opus")!!.readBytes()

    private fun pages(b: ByteArray): List<OggOpusTags.Page> {
        val input = ByteArrayInputStream(b)
        return generateSequence { OggOpusTags.readPage(input) }.toList()
    }

    @Test fun crcMatchesRealEncoder() {
        // reescrever cada pagina sem mudar nada tem que dar os mesmos bytes:
        // prova o CRC contra um arquivo feito pelo libopus/ffmpeg
        val out = ByteArrayOutputStream()
        pages(fixture).forEach { it.write(out) }
        assertArrayEquals(fixture, out.toByteArray())
    }

    @Test fun readsExistingTagsWithAccents() {
        val t = OggOpusTags.read(ByteArrayInputStream(fixture))
        assertEquals("Ação Teste", t.get("title"))
        assertEquals("Marília", t.get("ARTIST"))
    }

    @Test fun rewriteSmallTagsKeepsAudioPagesIntact() {
        val tags = OggOpusTags.read(ByteArrayInputStream(fixture)).with("TITLE", "Novo").with("LYRICS", "[00:01.00]oi")
        val out = ByteArrayOutputStream()
        OggOpusTags.write(ByteArrayInputStream(fixture), out, tags)
        val back = OggOpusTags.read(ByteArrayInputStream(out.toByteArray()))
        assertEquals("Novo", back.get("TITLE"))
        assertEquals("[00:01.00]oi", back.get("LYRICS"))
        assertEquals("Marília", back.get("ARTIST"))
        val a = pages(fixture).drop(2)
        val b = pages(out.toByteArray()).drop(2)
        assertEquals(a.size, b.size)
        for (i in a.indices) assertArrayEquals(a[i].data, b[i].data)
    }

    @Test fun bigCoverSpansPagesAndRenumbersSequence() {
        val image = ByteArray(200_000) { (it * 31).toByte() }
        val pic = OggOpusTags.pictureBlock(image, "image/jpeg", 600, 600)
        val tags = OggOpusTags.read(ByteArrayInputStream(fixture)).with("METADATA_BLOCK_PICTURE", pic)
        val out = ByteArrayOutputStream()
        OggOpusTags.write(ByteArrayInputStream(fixture), out, tags)
        val written = pages(out.toByteArray())
        // sequencia continua sem buraco, senao players param no meio
        written.forEachIndexed { i, p -> assertEquals(i, p.sequence) }
        assertTrue(written.size > pages(fixture).size)
        assertTrue(written[2].headerType and 0x01 == 0x01) // continuacao do pacote
        val back = OggOpusTags.read(ByteArrayInputStream(out.toByteArray()))
        assertArrayEquals(image, OggOpusTags.decodePicture(back.get("METADATA_BLOCK_PICTURE")!!))
        // e encolher de volta tambem renumera
        val out2 = ByteArrayOutputStream()
        OggOpusTags.write(ByteArrayInputStream(out.toByteArray()), out2, back.with("METADATA_BLOCK_PICTURE", null))
        pages(out2.toByteArray()).forEachIndexed { i, p -> assertEquals(i, p.sequence) }
        assertEquals(pages(fixture).size, pages(out2.toByteArray()).size)
    }

    @Test fun packetOfExactly255MultipleEndsWithZeroLacing() {
        val packet = ByteArray(510)
        val p = OggOpusTags.paginate(packet, 1, 1)
        assertEquals(listOf(255, 255, 0), p.single().segments.toList())
    }
}
