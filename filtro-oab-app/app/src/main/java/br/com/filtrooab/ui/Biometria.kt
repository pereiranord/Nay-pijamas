package br.com.filtrooab.ui

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/** Digital / rosto do próprio celular. Nada sai do aparelho: quem confere é o Android. */
object Biometria {
    private const val TIPOS = BIOMETRIC_STRONG or BIOMETRIC_WEAK

    fun atividade(ctx: Context): FragmentActivity? {
        var c: Context? = ctx
        while (c is ContextWrapper) { if (c is FragmentActivity) return c; c = c.baseContext }
        return null
    }

    /** null = pode usar; senão, o motivo. */
    fun motivoIndisponivel(ctx: Context): String? = when (BiometricManager.from(ctx).canAuthenticate(TIPOS)) {
        BiometricManager.BIOMETRIC_SUCCESS -> null
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "Cadastre uma digital nas configurações do celular primeiro"
        BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "Este celular não tem leitor de digital"
        else -> "Digital indisponível agora"
    }

    fun pedir(
        ctx: Context, titulo: String, subtitulo: String,
        ok: () -> Unit, falhou: (String) -> Unit = {},
    ) {
        val act = atividade(ctx) ?: return falhou("Digital indisponível")
        val prompt = BiometricPrompt(act, ContextCompat.getMainExecutor(act), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = ok()
            override fun onAuthenticationError(codigo: Int, msg: CharSequence) {
                if (codigo != BiometricPrompt.ERROR_NEGATIVE_BUTTON && codigo != BiometricPrompt.ERROR_USER_CANCELED &&
                    codigo != BiometricPrompt.ERROR_CANCELED) falhou(msg.toString())
            }
        })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(titulo).setSubtitle(subtitulo)
            .setNegativeButtonText("Usar senha")
            .setAllowedAuthenticators(TIPOS)
            .build()
        try { prompt.authenticate(info) } catch (e: Exception) { falhou(e.message ?: "Digital indisponível") }
    }
}
