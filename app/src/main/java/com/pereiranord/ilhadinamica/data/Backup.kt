package com.pereiranord.ilhadinamica.data

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import com.pereiranord.ilhadinamica.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Saves every setting to a JSON file the user picks (and reads it back). The history is never included. */
object Backup {
    private const val FORMAT = 1

    suspend fun export(ctx: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val values = JSONObject()
            for ((k, v) in Prefs.exportAll()) {
                val o = JSONObject()
                when (v) {
                    is Boolean -> o.put("t", "b").put("v", v)
                    is Int -> o.put("t", "i").put("v", v)
                    is Long -> o.put("t", "l").put("v", v)
                    is Float -> o.put("t", "f").put("v", v.toDouble())
                    is String -> o.put("t", "s").put("v", v)
                    is Set<*> -> o.put("t", "set").put("v", JSONArray(v.filterIsInstance<String>()))
                    else -> continue
                }
                values.put(k, o)
            }
            val root = JSONObject().put("app", "ilha-dinamica").put("format", FORMAT).put("values", values)
            ctx.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(root.toString(2).toByteArray()) }
            true
        }.getOrDefault(false)
    }

    suspend fun import(ctx: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val text = ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
            val root = JSONObject(text)
            require(root.optString("app") == "ilha-dinamica")
            val values = root.getJSONObject("values")
            val map = mutableMapOf<String, Any?>()
            for (k in values.keys()) {
                val o = values.getJSONObject(k)
                map[k] = when (o.getString("t")) {
                    "b" -> o.getBoolean("v")
                    "i" -> o.getInt("v")
                    "l" -> o.getLong("v")
                    "f" -> o.getDouble("v").toFloat()
                    "s" -> o.getString("v")
                    "set" -> o.getJSONArray("v").let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }
                    else -> null
                }
            }
            Prefs.importAll(map)
            true
        }.getOrDefault(false)
    }

    class Preset(@StringRes val title: Int, @StringRes val summary: Int, val apply: () -> Unit)

    /** Ready-made looks. They only touch the look of the island, never what it shows. */
    val presets = listOf(
        Preset(R.string.preset_glass, R.string.preset_glass_d) {
            Settings.style.set(IslandStyle.GLASS); Settings.effect.set(IslandEffect.NONE); Settings.motion.set(MotionPreset.WIGGLY)
            Settings.glassTint.set(0.75f); Settings.glassBlur.set(40f); Settings.borderWidth.set(0f); Settings.entryColorFlash.set(false)
        },
        Preset(R.string.preset_material, R.string.preset_material_d) {
            Settings.style.set(IslandStyle.MATERIAL); Settings.effect.set(IslandEffect.NONE); Settings.motion.set(MotionPreset.SNAPPY)
            Settings.borderWidth.set(0f); Settings.entryColorFlash.set(false)
        },
        Preset(R.string.preset_amoled, R.string.preset_amoled_d) {
            Settings.style.set(IslandStyle.AMOLED); Settings.effect.set(IslandEffect.NONE); Settings.motion.set(MotionPreset.GENTLE)
            Settings.borderWidth.set(0f); Settings.entryColorFlash.set(false); Settings.batteryRing.set(false)
        },
        Preset(R.string.preset_party, R.string.preset_party_d) {
            Settings.style.set(IslandStyle.GLASS); Settings.effect.set(IslandEffect.HALO); Settings.motion.set(MotionPreset.GOOEY)
            Settings.borderWidth.set(1f); Settings.entryColorFlash.set(true); Settings.batteryRing.set(true)
        },
    )
}
