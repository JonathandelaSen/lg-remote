package com.jonathandelasen.lgremote.widget

import android.content.Context
import androidx.core.content.edit

/** Guarda los botones elegidos para cada widget, por su identificador. */
class WidgetStore(context: Context) {
    private val prefs = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)

    operator fun get(widgetId: Int): WidgetButtons = WidgetButtons.decode(prefs.getString("$widgetId", null))

    operator fun set(widgetId: Int, buttons: WidgetButtons) = prefs.edit { putString("$widgetId", buttons.encode()) }

    fun remove(widgetIds: IntArray) = prefs.edit { widgetIds.forEach { remove("$it") } }

    /** Al restaurar una copia de seguridad en otro móvil, los widgets cambian de identificador. */
    fun rename(oldIds: IntArray, newIds: IntArray) {
        val saved = oldIds.map { prefs.getString("$it", null) }
        prefs.edit {
            oldIds.forEach { remove("$it") }
            newIds.zip(saved) { id, buttons -> putString("$id", buttons) }
        }
    }
}
