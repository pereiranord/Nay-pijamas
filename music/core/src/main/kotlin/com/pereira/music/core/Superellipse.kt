package com.pereira.music.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/**
 * Pontos de um canto em superelipse (|x|^n + |y|^n = 1), o canto "continuo"
 * da Apple. n = 2 e um arco de circulo; n ~ 4-5 da o squircle.
 * Retorna pontos do quarto superior-esquerdo, de (0, r) ate (r, 0),
 * em coordenadas locais do canto.
 */
object Superellipse {
    fun corner(radius: Float, exponent: Float, segments: Int = 16): List<Pair<Float, Float>> {
        require(segments >= 2)
        val out = ArrayList<Pair<Float, Float>>(segments + 1)
        val e = 2.0 / exponent
        for (i in 0..segments) {
            val th = PI + (PI / 2) * i / segments // de 180 a 270 graus
            val c = cos(th)
            val s = sin(th)
            val x = sign(c) * abs(c).pow(e)
            val y = sign(s) * abs(s).pow(e)
            // centro do canto em (r, r)
            out += (radius + (x * radius).toFloat()) to (radius + (y * radius).toFloat())
        }
        return out
    }
}
