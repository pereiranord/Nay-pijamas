package com.pereiranord.ilhadinamica.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Every setting of the app lives in one SharedPreferences file, read and written through typed [Pref]s.
 * Nothing leaves the phone: this file is excluded from cloud backup (see backup rules).
 */
object Prefs {
    private const val FILE = "ilha_settings"
    private lateinit var sp: SharedPreferences

    fun init(context: Context) {
        if (!::sp.isInitialized) sp = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    }

    internal val store: SharedPreferences get() = sp

    /** Emits the key of every setting that changes. */
    fun changes(): Flow<String> = callbackFlow {
        val l = SharedPreferences.OnSharedPreferenceChangeListener { _, key -> if (key != null) trySend(key) }
        sp.registerOnSharedPreferenceChangeListener(l)
        awaitClose { sp.unregisterOnSharedPreferenceChangeListener(l) }
    }

    /** Every setting as text, for the backup file. */
    fun exportAll(): Map<String, Any?> = sp.all.filterKeys { it !in NOT_EXPORTED }

    fun importAll(values: Map<String, Any?>) {
        val e = sp.edit()
        for ((k, v) in values) {
            if (k in NOT_EXPORTED) continue
            when (v) {
                is Boolean -> e.putBoolean(k, v)
                is Int -> e.putInt(k, v)
                is Long -> e.putLong(k, v)
                is Float -> e.putFloat(k, v)
                is Double -> e.putFloat(k, v.toFloat())
                is String -> e.putString(k, v)
                is Set<*> -> e.putStringSet(k, v.filterIsInstance<String>().toSet())
            }
        }
        e.apply()
    }

    fun resetKeys(prefix: String) {
        val e = sp.edit()
        sp.all.keys.filter { it.startsWith(prefix) }.forEach { e.remove(it) }
        e.apply()
    }

    private val NOT_EXPORTED = setOf("app.onboardingDone", "upd.lastCheck", "upd.cache")
}

sealed class Pref<T>(val key: String, val default: T) {
    abstract fun get(): T
    abstract fun set(value: T)
    fun reset() = Prefs.store.edit().remove(key).apply()
}

class BoolPref(key: String, default: Boolean) : Pref<Boolean>(key, default) {
    override fun get() = Prefs.store.getBoolean(key, default)
    override fun set(value: Boolean) = Prefs.store.edit().putBoolean(key, value).apply()
}

class IntPref(key: String, default: Int) : Pref<Int>(key, default) {
    override fun get() = Prefs.store.getInt(key, default)
    override fun set(value: Int) = Prefs.store.edit().putInt(key, value).apply()
}

class FloatPref(key: String, default: Float) : Pref<Float>(key, default) {
    override fun get() = Prefs.store.getFloat(key, default)
    override fun set(value: Float) = Prefs.store.edit().putFloat(key, value).apply()
}

class StringPref(key: String, default: String) : Pref<String>(key, default) {
    override fun get(): String = Prefs.store.getString(key, default) ?: default
    override fun set(value: String) = Prefs.store.edit().putString(key, value).apply()
}

class SetPref(key: String, default: Set<String>) : Pref<Set<String>>(key, default) {
    override fun get(): Set<String> = Prefs.store.getStringSet(key, default)?.toSet() ?: default
    override fun set(value: Set<String>) = Prefs.store.edit().putStringSet(key, value).apply()
}

/** An enum stored by name. */
class EnumPref<E : Enum<E>>(key: String, default: E, private val values: Array<E>) : Pref<E>(key, default) {
    override fun get(): E = Prefs.store.getString(key, null)?.let { n -> values.firstOrNull { it.name == n } } ?: default
    override fun set(value: E) = Prefs.store.edit().putString(key, value.name).apply()
}

inline fun <reified E : Enum<E>> enumPref(key: String, default: E) = EnumPref(key, default, enumValues<E>())

/** Compose state bound to a setting: reading recomposes when it changes, writing saves it. */
@Composable
fun <T> Pref<T>.state(): MutableState<T> {
    val pref = this
    val holder = remember(pref.key) {
        object : MutableState<T> {
            val inner = mutableStateOf(pref.get())
            override var value: T
                get() = inner.value
                set(v) { inner.value = v; pref.set(v) }
            override fun component1() = value
            override fun component2(): (T) -> Unit = { value = it }
        }
    }
    DisposableEffect(pref.key) {
        val l = SharedPreferences.OnSharedPreferenceChangeListener { _, k -> if (k == pref.key) holder.inner.value = pref.get() }
        Prefs.store.registerOnSharedPreferenceChangeListener(l)
        onDispose { Prefs.store.unregisterOnSharedPreferenceChangeListener(l) }
    }
    return holder
}
