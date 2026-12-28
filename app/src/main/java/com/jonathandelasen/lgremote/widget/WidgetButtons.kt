package com.jonathandelasen.lgremote.widget

import com.jonathandelasen.lgremote.ir.LgKey

/**
 * Los botones de un widget, por filas y de izquierda a derecha. `null` es el que abre la app.
 * Puede tener entre 1 y [MAX_SIZE] botones; el reparto en columnas se ajusta al tamaño del widget.
 */
data class WidgetButtons(val keys: List<LgKey?>) {
    init {
        require(keys.size in 1..MAX_SIZE) { "Un widget tiene entre 1 y $MAX_SIZE botones, no ${keys.size}" }
    }

    val rows: List<List<LgKey?>> get() = rows(COLUMNS)

    fun rows(columns: Int): List<List<LgKey?>> = keys.chunked(columns.coerceAtLeast(1))

    /**
     * Número de columnas que mejor aprovecha el hueco actual del widget. Si no hay medidas
     * válidas (p. ej. al crearlo), usa hasta [COLUMNS].
     */
    fun columnsFor(widthDp: Int, heightDp: Int): Int {
        val count = keys.size
        if (count <= 1) return 1
        if (widthDp <= 0 || heightDp <= 0) return minOf(COLUMNS, count)

        val targetAspect = 1.15f
        var bestCols = 1
        var bestScore = -1f
        for (cols in 1..count) {
            val rowCount = (count + cols - 1) / cols
            val cellW = widthDp.toFloat() / cols
            val cellH = heightDp.toFloat() / rowCount
            val score = minOf(cellW / targetAspect, cellH)
            if (score > bestScore + 0.5f) {
                bestScore = score
                bestCols = cols
            }
        }
        return bestCols
    }

    fun with(position: Int, key: LgKey?) =
        WidgetButtons(keys.toMutableList().also { it[position] = key })

    fun plus(key: LgKey?): WidgetButtons =
        if (keys.size >= MAX_SIZE) this else WidgetButtons(keys + key)

    fun withoutAt(position: Int): WidgetButtons =
        if (keys.size <= 1 || position !in keys.indices) this else WidgetButtons(keys.toMutableList().also { it.removeAt(position) })

    /** Se guardan los nombres y no los números de orden: así se pueden añadir teclas a [LgKey] sin romper nada. */
    fun encode(): String = keys.joinToString(",") { it?.name ?: OPEN_APP }

    companion object {
        const val COLUMNS = 4
        const val SIZE = 2 * COLUMNS
        const val MAX_SIZE = 60
        private const val OPEN_APP = "APP"

        val Default = WidgetButtons(
            listOf(
                LgKey.POWER, LgKey.VOL_UP, LgKey.CH_UP, LgKey.MUTE,
                LgKey.HDMI_1, LgKey.VOL_DOWN, LgKey.CH_DOWN, null,
            ),
        )

        /**
         * Recupera la lista guardada. Las teclas que ya no existan vuelven a su valor de [Default]
         * si están dentro de los 8 primeros huecos, o se descartan si son huecos añadidos.
         */
        fun decode(text: String?): WidgetButtons {
            if (text.isNullOrBlank()) return Default
            val names = text.split(",")
            if (names.isEmpty() || names.size > MAX_SIZE) return Default
            val decoded = names.mapIndexedNotNull { i, name ->
                when (name) {
                    OPEN_APP -> null to true
                    else -> {
                        val found = LgKey.entries.find { it.name == name }
                        if (found != null) found to true
                        else if (i < Default.keys.size) Default.keys[i] to true
                        else null to false
                    }
                }
            }.filter { it.second }.map { it.first }
            return if (decoded.isEmpty()) Default else WidgetButtons(decoded)
        }
    }
}
