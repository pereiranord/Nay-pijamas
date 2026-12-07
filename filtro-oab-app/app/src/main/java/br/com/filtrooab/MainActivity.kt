package br.com.filtrooab

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.compose.runtime.snapshotFlow
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import br.com.filtrooab.ui.App

/** FragmentActivity porque a janela de digital do Android precisa dela. */
class MainActivity : FragmentActivity() {
    private val vm: AppVM by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Cria o ViewModel AQUI, fora de qualquer leitura de estado do Compose.
        // (Na 1.7 ele nascia dentro do snapshotFlow abaixo, que é só-leitura, e o app fechava ao abrir.)
        val vm = this.vm
        enableEdgeToEdge()
        if (savedInstanceState == null) receber(intent)
        setContent { App(vm) }
        // "Esconder conteúdo": tela preta nos apps recentes e sem print.
        lifecycleScope.launch {
            snapshotFlow { vm.config.ocultarTela }.collect { sim ->
                if (sim) window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    override fun onStart() { super.onStart(); vm.voltou(SystemClock.elapsedRealtime()) }
    override fun onStop() { super.onStop(); vm.saiu(SystemClock.elapsedRealtime()) }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receber(intent)
    }

    /** TXT aberto/compartilhado de outro app (WhatsApp, Arquivos...). */
    private fun receber(i: Intent?) {
        i ?: return
        val uris = mutableListOf<Uri>()
        when (i.action) {
            Intent.ACTION_VIEW -> i.data?.let { uris += it }
            Intent.ACTION_SEND -> extraUri(i)?.let { uris += it }
            Intent.ACTION_SEND_MULTIPLE -> uris += extraUris(i)
        }
        if (uris.isNotEmpty()) vm.importar(uris)
    }

    @Suppress("DEPRECATION")
    private fun extraUri(i: Intent): Uri? =
        if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        else i.getParcelableExtra(Intent.EXTRA_STREAM)

    @Suppress("DEPRECATION")
    private fun extraUris(i: Intent): List<Uri> =
        (if (Build.VERSION.SDK_INT >= 33) i.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
        else i.getParcelableArrayListExtra(Intent.EXTRA_STREAM)).orEmpty()
}
