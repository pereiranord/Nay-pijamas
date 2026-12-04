package com.pereiranord.ilhadinamica.ui

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/**
 * Display names of the settings enums: string resources named `e_<enum>_<value>` (for example
 * `e_islandstyle_glass`), in the three languages. Kept from resource shrinking by res/raw/keep.xml.
 */
@SuppressLint("DiscouragedApi")
fun Context.enumLabel(e: Enum<*>): String {
    val name = "e_${e.javaClass.simpleName.lowercase()}_${e.name.lowercase()}"
    val id = resources.getIdentifier(name, "string", packageName)
    return if (id != 0) getString(id) else e.name.lowercase().replaceFirstChar { it.uppercase() }.replace('_', ' ')
}

@Composable
fun label(e: Enum<*>): String = LocalContext.current.enumLabel(e)

@Composable
fun <E : Enum<E>> options(values: Iterable<E>): List<Pair<E, String>> {
    val ctx = LocalContext.current
    return values.map { it to ctx.enumLabel(it) }
}

/** Non-composable access for components. */
object LabelsAccess {
    fun Context.label(e: Enum<*>) = enumLabel(e)
}
