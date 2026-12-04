package com.pereiranord.ilhadinamica.util

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import com.pereiranord.ilhadinamica.data.AppLanguage
import com.pereiranord.ilhadinamica.data.Settings
import java.util.Locale

/** Language chosen inside the app (Portuguese, English, Spanish or the phone's language). */
object AppLocale {
    fun apply(context: Context, lang: AppLanguage) {
        Settings.language.set(lang)
        if (Build.VERSION.SDK_INT >= 33) {
            val lm = context.getSystemService(LocaleManager::class.java)
            lm.applicationLocales = if (lang == AppLanguage.SYSTEM) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(lang.tag)
        } else {
            (context as? android.app.Activity)?.recreate()
        }
    }

    /** Context whose resources speak the chosen language (activities before Android 13, and the island windows). */
    fun wrap(base: Context): Context {
        val lang = runCatching { Settings.language.get() }.getOrDefault(AppLanguage.SYSTEM)
        if (lang == AppLanguage.SYSTEM) return base
        if (Build.VERSION.SDK_INT >= 33 && base is android.app.Activity) return base
        val cfg = Configuration(base.resources.configuration)
        cfg.setLocales(LocaleList(Locale.forLanguageTag(lang.tag)))
        return base.createConfigurationContext(cfg)
    }

    /** The language the app is showing now, as a two-letter code (pt, en, es). */
    fun current(context: Context): String {
        val lang = Settings.language.get()
        val tag = if (lang != AppLanguage.SYSTEM) lang.tag else context.resources.configuration.locales[0].language
        return when {
            tag.startsWith("pt") -> "pt"
            tag.startsWith("es") -> "es"
            else -> "en"
        }
    }
}
