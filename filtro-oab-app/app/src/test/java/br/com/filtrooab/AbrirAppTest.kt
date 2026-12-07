package br.com.filtrooab

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/** Abre a MainActivity de verdade, do jeito que o celular abre ao tocar no ícone. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 34])
class AbrirAppTest {
    @Test fun abreSemErro() {
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        ShadowLooper.idleMainLooper()
        c.pause().stop()
        ShadowLooper.idleMainLooper()
        c.start().resume()
        ShadowLooper.idleMainLooper()
        c.pause().stop().destroy()
    }
}
