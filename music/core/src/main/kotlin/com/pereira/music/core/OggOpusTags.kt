package com.pereira.music.core

import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.util.Base64

/** Vorbis comment: o formato de tag do Opus, do Vorbis e do FLAC. */
data class VorbisComments(
    val vendor: String,
    val fields: List<Pair<String, String>>,
) {
    fun get(key: String): String? = fields.firstOrNull { it.first.equals(key, ignoreCase = true) }?.second

    fun all(key: String): List<String> = fields.filter { it.first.equals(key, ignoreCase = true) }.map { it.second }

    /** Troca todos os valores de [key]; null ou vazio remove. */
    fun with(key: String, value: String?): VorbisComments {
        val k = key.uppercase()
        val kept = fields.filterNot { it.first.equals(k, ignoreCase = true) }
        return copy(fields = if (value.isNullOrEmpty()) kept else kept + (k to value))
    }
}

class OggFormatException(msg: String) : Exception(msg)

/**
 * Leitura e escrita de tag em Ogg Opus sem regravar o audio.
 *
 * Existe porque o jaudiotagger nao escreve Opus, e Opus e o formato que o
 * YouTube entrega na melhor qualidade. O audio e copiado pagina por pagina;
 * so as paginas de cabecalho de comentario sao refeitas, e o numero de
 * sequencia das seguintes e corrigido (com CRC) quando a quantidade muda.
 */
object OggOpusTags {
    private const val OPUS_TAGS = "OpusTags"

    class Page(
        val headerType: Int,
        val granule: Long,
        val serial: Int,
        var sequence: Int,
        val segments: IntArray,
        val data: ByteArray,
    ) {
        /** O ultimo pacote desta pagina continua na proxima. */
        val endsOpen: Boolean get() = segments.isNotEmpty() && segments.last() == 255

        fun write(out: OutputStream) {
            val header = ByteArray(27 + segments.size)
            "OggS".toByteArray().copyInto(header, 0)
            header[4] = 0
            header[5] = headerType.toByte()
            putLe64(header, 6, granule)
            putLe32(header, 14, serial)
            putLe32(header, 18, sequence)
            // CRC calculado com o campo zerado
            header[26] = segments.size.toByte()
            for (i in segments.indices) header[27 + i] = segments[i].toByte()
            val crc = OggCrc.update(OggCrc.update(0, header, 0, header.size), data, 0, data.size)
            putLe32(header, 22, crc)
            out.write(header)
            out.write(data)
        }
    }

    fun readPage(input: InputStream): Page? {
        val head = ByteArray(27)
        val n = readFully(input, head, 0, 27)
        if (n == 0) return null
        if (n < 27) throw EOFException("pagina Ogg truncada")
        if (head[0] != 'O'.code.toByte() || head[1] != 'g'.code.toByte() ||
            head[2] != 'g'.code.toByte() || head[3] != 'S'.code.toByte()
        ) throw OggFormatException("sem capture pattern OggS")
        val segCount = head[26].toInt() and 0xFF
        val segTable = ByteArray(segCount)
        if (readFully(input, segTable, 0, segCount) < segCount) throw EOFException("tabela de segmentos truncada")
        val segments = IntArray(segCount) { segTable[it].toInt() and 0xFF }
        val size = segments.sum()
        val data = ByteArray(size)
        if (readFully(input, data, 0, size) < size) throw EOFException("dados da pagina truncados")
        return Page(
            headerType = head[5].toInt() and 0xFF,
            granule = le64(head, 6),
            serial = le32(head, 14),
            sequence = le32(head, 18),
            segments = segments,
            data = data,
        )
    }

    fun read(input: InputStream): VorbisComments {
        val first = readPage(input) ?: throw OggFormatException("arquivo vazio")
        if (!startsWith(first.data, "OpusHead")) throw OggFormatException("nao e Ogg Opus")
        return parseTags(readTagsPacket(input, first.serial).first)
    }

    /**
     * Copia [input] para [output] trocando os comentarios por [tags].
     * Nada e escrito no arquivo original: quem chama grava num temporario e
     * troca no fim, para que um app fechado no meio nao destrua a musica.
     */
    fun write(input: InputStream, output: OutputStream, tags: VorbisComments) {
        val first = readPage(input) ?: throw OggFormatException("arquivo vazio")
        if (!startsWith(first.data, "OpusHead")) throw OggFormatException("nao e Ogg Opus")
        val (oldPacket, oldPageCount) = readTagsPacket(input, first.serial)
        val extra = trailingData(oldPacket)
        val packet = buildTags(tags, extra)
        first.write(output)
        val newPages = paginate(packet, first.serial, startSequence = 1)
        newPages.forEach { it.write(output) }
        val shift = newPages.size - oldPageCount
        while (true) {
            val p = readPage(input) ?: break
            if (p.serial != first.serial) throw OggFormatException("mais de um fluxo logico nao e suportado")
            if (shift != 0) p.sequence += shift
            p.write(output)
        }
        output.flush()
    }

    private fun readTagsPacket(input: InputStream, serial: Int): Pair<ByteArray, Int> {
        val buf = ByteArrayOutputStream()
        var pages = 0
        while (true) {
            val p = readPage(input) ?: throw OggFormatException("fim antes do OpusTags")
            if (p.serial != serial) throw OggFormatException("mais de um fluxo logico nao e suportado")
            pages++
            buf.write(p.data)
            if (!p.endsOpen) {
                // pelo spec o OpusTags termina a pagina; segmento < 255 antes do
                // ultimo significa outro pacote (audio) dividindo a pagina
                if (p.segments.dropLast(1).any { it < 255 }) {
                    throw OggFormatException("OpusTags dividindo pagina com audio")
                }
                val total = buf.toByteArray()
                return total to pages
            }
        }
    }

    fun parseTags(packet: ByteArray): VorbisComments {
        if (!startsWith(packet, OPUS_TAGS)) throw OggFormatException("cabecalho OpusTags ausente")
        var pos = 8
        val vendorLen = le32(packet, pos); pos += 4
        if (vendorLen < 0 || pos + vendorLen > packet.size) throw OggFormatException("vendor invalido")
        val vendor = String(packet, pos, vendorLen, Charsets.UTF_8); pos += vendorLen
        val count = le32(packet, pos); pos += 4
        val fields = ArrayList<Pair<String, String>>()
        repeat(count) {
            val len = le32(packet, pos); pos += 4
            if (len < 0 || pos + len > packet.size) throw OggFormatException("comentario invalido")
            val s = String(packet, pos, len, Charsets.UTF_8); pos += len
            val eq = s.indexOf('=')
            if (eq > 0) fields += s.substring(0, eq).uppercase() to s.substring(eq + 1)
        }
        return VorbisComments(vendor, fields)
    }

    private fun trailingData(packet: ByteArray): ByteArray {
        var pos = 8
        pos += 4 + le32(packet, pos)
        val count = le32(packet, pos); pos += 4
        repeat(count) { pos += 4 + le32(packet, pos) }
        // so preserva se o primeiro bit diz que e dado binario; senao e padding
        if (pos < packet.size && (packet[pos].toInt() and 1) == 1) return packet.copyOfRange(pos, packet.size)
        return ByteArray(0)
    }

    fun buildTags(tags: VorbisComments, extra: ByteArray = ByteArray(0)): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(OPUS_TAGS.toByteArray())
        val vendor = tags.vendor.toByteArray(Charsets.UTF_8)
        out.write(le32Bytes(vendor.size)); out.write(vendor)
        out.write(le32Bytes(tags.fields.size))
        for ((k, v) in tags.fields) {
            val b = "$k=$v".toByteArray(Charsets.UTF_8)
            out.write(le32Bytes(b.size)); out.write(b)
        }
        out.write(extra)
        return out.toByteArray()
    }

    /** Pacote -> paginas de no maximo 255 segmentos, granule 0 (cabecalho). */
    fun paginate(packet: ByteArray, serial: Int, startSequence: Int): List<Page> {
        val lacing = ArrayList<Int>()
        var remaining = packet.size
        while (remaining >= 255) { lacing += 255; remaining -= 255 }
        lacing += remaining // termina com < 255 (pode ser 0)
        val pages = ArrayList<Page>()
        var offset = 0
        var i = 0
        var seq = startSequence
        while (i < lacing.size) {
            val segs = lacing.subList(i, minOf(i + 255, lacing.size)).toIntArray()
            val size = segs.sum()
            val continued = i > 0
            pages += Page(
                headerType = if (continued) 0x01 else 0x00,
                granule = 0,
                serial = serial,
                sequence = seq++,
                segments = segs,
                data = packet.copyOfRange(offset, offset + size),
            )
            offset += size
            i += segs.size
        }
        return pages
    }

    // --- capa ---------------------------------------------------------------

    /** METADATA_BLOCK_PICTURE (bloco de imagem do FLAC em base64), tipo 3 = capa frontal. */
    fun pictureBlock(image: ByteArray, mime: String, width: Int, height: Int): String {
        val out = ByteArrayOutputStream()
        fun be32(v: Int) {
            out.write(v ushr 24 and 0xFF); out.write(v ushr 16 and 0xFF)
            out.write(v ushr 8 and 0xFF); out.write(v and 0xFF)
        }
        val m = mime.toByteArray(Charsets.US_ASCII)
        be32(3); be32(m.size); out.write(m)
        be32(0)
        be32(width); be32(height); be32(24); be32(0)
        be32(image.size); out.write(image)
        return Base64.getEncoder().encodeToString(out.toByteArray())
    }

    fun decodePicture(base64: String): ByteArray? = runCatching {
        val b = Base64.getDecoder().decode(base64)
        var pos = 4
        fun be32(): Int {
            val v = (b[pos].toInt() and 0xFF shl 24) or (b[pos + 1].toInt() and 0xFF shl 16) or
                (b[pos + 2].toInt() and 0xFF shl 8) or (b[pos + 3].toInt() and 0xFF)
            pos += 4; return v
        }
        val mimeLen = be32(); pos += mimeLen
        val descLen = be32(); pos += descLen
        pos += 16
        val len = be32()
        b.copyOfRange(pos, pos + len)
    }.getOrNull()

    // --- bytes ----------------------------------------------------------------

    private fun readFully(input: InputStream, b: ByteArray, off: Int, len: Int): Int {
        var total = 0
        while (total < len) {
            val r = input.read(b, off + total, len - total)
            if (r < 0) break
            total += r
        }
        return total
    }

    private fun startsWith(b: ByteArray, s: String): Boolean =
        b.size >= s.length && s.indices.all { b[it] == s[it].code.toByte() }

    private fun le32(b: ByteArray, o: Int): Int =
        (b[o].toInt() and 0xFF) or (b[o + 1].toInt() and 0xFF shl 8) or
            (b[o + 2].toInt() and 0xFF shl 16) or (b[o + 3].toInt() and 0xFF shl 24)

    private fun le64(b: ByteArray, o: Int): Long =
        (le32(b, o).toLong() and 0xFFFFFFFFL) or (le32(b, o + 4).toLong() shl 32)

    private fun le32Bytes(v: Int) = byteArrayOf(v.toByte(), (v ushr 8).toByte(), (v ushr 16).toByte(), (v ushr 24).toByte())

    private fun putLe32(b: ByteArray, o: Int, v: Int) {
        b[o] = v.toByte(); b[o + 1] = (v ushr 8).toByte(); b[o + 2] = (v ushr 16).toByte(); b[o + 3] = (v ushr 24).toByte()
    }

    private fun putLe64(b: ByteArray, o: Int, v: Long) {
        putLe32(b, o, v.toInt()); putLe32(b, o + 4, (v ushr 32).toInt())
    }
}

/** CRC do Ogg: polinomio 0x04C11DB7, sem reflexao, valor inicial 0. */
object OggCrc {
    private val table = IntArray(256) { i ->
        var r = i shl 24
        repeat(8) { r = if (r and 0x80000000.toInt() != 0) (r shl 1) xor 0x04C11DB7 else r shl 1 }
        r
    }

    fun update(crc: Int, b: ByteArray, off: Int, len: Int): Int {
        var c = crc
        for (i in off until off + len) {
            c = (c shl 8) xor table[((c ushr 24) xor (b[i].toInt() and 0xFF)) and 0xFF]
        }
        return c
    }
}
