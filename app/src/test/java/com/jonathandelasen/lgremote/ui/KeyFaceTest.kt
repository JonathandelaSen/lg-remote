package com.jonathandelasen.lgremote.ui

import com.jonathandelasen.lgremote.ir.LgKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyFaceTest {

    private val faces = (LgKey.entries + null).associateWith { KeyFace.of(it) }

    @Test
    fun `todos los botones se ven y tienen nombre para el lector de pantalla`() {
        for ((key, face) in faces) {
            assertTrue("$key no se ve", face.icon != null || face.label != null || face.color != Palette.Key)
            assertTrue("$key no tiene nombre", face.description != null || !face.label.isNullOrBlank())
        }
    }

    @Test
    fun `no hay dos botones que se vean igual ni que se llamen igual`() {
        val looks = faces.values.groupBy { Triple(it.icon, it.label, it.color) }
        assertEquals(faces.size, looks.size)
        assertEquals(faces.size, faces.values.map { it.description ?: it.label }.toSet().size)
    }

    @Test
    fun `cada HDMI lleva su número`() {
        val hdmi = listOf(LgKey.HDMI_1, LgKey.HDMI_2, LgKey.HDMI_3, LgKey.HDMI_4)
        assertEquals(listOf("HDMI 1", "HDMI 2", "HDMI 3", "HDMI 4"), hdmi.map { KeyFace.of(it).label })
    }
}
