package com.jonathandelasen.lgremote.widget

import com.jonathandelasen.lgremote.ir.LgKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetButtonsTest {

    private val custom = WidgetButtons.Default.with(4, LgKey.HDMI_2).with(7, LgKey.OK)

    @Test
    fun `de fábrica trae lo básico, un HDMI y el botón de abrir la app`() {
        val keys = WidgetButtons.Default.keys
        assertTrue(keys.containsAll(listOf(LgKey.POWER, LgKey.VOL_UP, LgKey.VOL_DOWN, LgKey.HDMI_1, null)))
        assertEquals("No hay botones repetidos", keys.size, keys.toSet().size)
    }

    @Test
    fun `subir y bajar quedan uno encima del otro`() {
        val (top, bottom) = WidgetButtons.Default.rows
        assertEquals(top.indexOf(LgKey.VOL_UP), bottom.indexOf(LgKey.VOL_DOWN))
        assertEquals(top.indexOf(LgKey.CH_UP), bottom.indexOf(LgKey.CH_DOWN))
    }

    @Test
    fun `cambiar un botón no toca los demás`() {
        val changed = WidgetButtons.Default.with(4, LgKey.HDMI_3)
        assertEquals(LgKey.HDMI_3, changed.keys[4])
        assertEquals(WidgetButtons.Default, changed.with(4, LgKey.HDMI_1))
    }

    @Test
    fun `se pueden añadir y quitar botones entre 1 y el máximo`() {
        val single = WidgetButtons(listOf(LgKey.POWER))
        assertEquals(single, single.withoutAt(0))
        val two = single.plus(LgKey.MUTE)
        assertEquals(listOf(LgKey.POWER, LgKey.MUTE), two.keys)
        assertEquals(listOf(LgKey.MUTE), two.withoutAt(0).keys)

        val full = WidgetButtons(List(WidgetButtons.MAX_SIZE) { LgKey.POWER })
        assertEquals(WidgetButtons.MAX_SIZE, full.plus(LgKey.MUTE).keys.size)
    }

    @Test
    fun `el reparto en columnas se adapta al tamaño del widget`() {
        assertEquals(1, WidgetButtons(listOf(LgKey.POWER)).columnsFor(250, 110))
        assertEquals(1, WidgetButtons(listOf(LgKey.VOL_UP, LgKey.VOL_DOWN)).columnsFor(60, 130))
        assertEquals(2, WidgetButtons(listOf(LgKey.VOL_UP, LgKey.VOL_DOWN)).columnsFor(130, 60))
        assertEquals(4, WidgetButtons.Default.columnsFor(250, 110))
        assertEquals(2, WidgetButtons.Default.columnsFor(130, 250))
        assertEquals(4, WidgetButtons.Default.columnsFor(0, 0))
    }

    @Test
    fun `lo guardado se recupera igual con cualquier número de botones`() {
        assertEquals(custom, WidgetButtons.decode(custom.encode()))
        assertEquals(WidgetButtons.Default, WidgetButtons.decode(WidgetButtons.Default.encode()))
        val single = WidgetButtons(listOf(LgKey.POWER))
        assertEquals(single, WidgetButtons.decode(single.encode()))
        val many = WidgetButtons((listOf(null) + LgKey.entries))
        assertEquals(many, WidgetButtons.decode(many.encode()))
        for (key in LgKey.entries) {
            assertEquals(key, WidgetButtons.decode(custom.with(0, key).encode()).keys[0])
        }
    }

    /** Si cambia este texto, los widgets ya colocados perderían sus botones al actualizar. */
    @Test
    fun `el formato guardado no cambia`() {
        assertEquals("POWER,VOL_UP,CH_UP,MUTE,HDMI_2,VOL_DOWN,CH_DOWN,OK", custom.encode())
        assertEquals("POWER,VOL_UP,CH_UP,MUTE,HDMI_1,VOL_DOWN,CH_DOWN,APP", WidgetButtons.Default.encode())
    }

    @Test
    fun `sin nada guardado, o si no se entiende, salen los de fábrica`() {
        assertEquals(WidgetButtons.Default, WidgetButtons.decode(null))
        assertEquals(WidgetButtons.Default, WidgetButtons.decode(""))
        assertEquals(WidgetButtons(listOf(LgKey.POWER, LgKey.MUTE)), WidgetButtons.decode("POWER,MUTE"))
        assertEquals(custom, WidgetButtons.decode(custom.encode().replace("POWER", "YA_NO_EXISTE")))
        assertEquals(WidgetButtons.Default, WidgetButtons.decode(List(WidgetButtons.MAX_SIZE + 1) { "POWER" }.joinToString(",")))
    }

    @Test
    fun `un widget no puede estar vacío ni pasar del máximo`() {
        assertThrows(IllegalArgumentException::class.java) { WidgetButtons(emptyList()) }
        assertThrows(IllegalArgumentException::class.java) {
            WidgetButtons(List(WidgetButtons.MAX_SIZE + 1) { LgKey.POWER })
        }
    }
}
