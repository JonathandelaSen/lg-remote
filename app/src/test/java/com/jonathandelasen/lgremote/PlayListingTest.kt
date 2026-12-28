package com.jonathandelasen.lgremote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * La ficha de Google Play (fastlane/metadata/android): si un texto pasa del límite de Play,
 * fastlane falla al subirla. Los tests de Gradle se ejecutan desde app/.
 */
class PlayListingTest {

    private val metadata = File("../fastlane/metadata/android")

    /** Carpeta `values-xx` de la app → idioma de la ficha en Play. */
    private val playLocale = mapOf(
        "en" to "en-US", "es" to "es-ES", "fr" to "fr-FR", "de" to "de-DE", "pt" to "pt-BR",
        "it" to "it-IT", "ru" to "ru-RU", "ja" to "ja-JP", "zh-rCN" to "zh-CN", "hi" to "hi-IN",
        "ar" to "ar", "in" to "id",
    )

    private val locales: List<File> = metadata.listFiles()!!.filter { it.isDirectory }

    private fun File.text(name: String) = File(this, name).readText().trimEnd('\n')

    @Test
    fun `la ficha está en los mismos idiomas que la app`() {
        val appLanguages = File("src/main/res").listFiles()!!
            .filter { it.name.startsWith("values-") && File(it, "strings.xml").exists() }
            .map { it.name.removePrefix("values-") } + "en"
        assertEquals(appLanguages.map { playLocale.getValue(it) }.toSet(), locales.map { it.name }.toSet())
    }

    @Test
    fun `los textos caben en los límites de Play`() {
        val limits = mapOf("title.txt" to 30, "short_description.txt" to 80, "full_description.txt" to 4000)
        for (dir in locales) {
            for ((file, max) in limits) {
                val text = dir.text(file)
                assertTrue("${dir.name}/$file está vacío", text.isNotBlank())
                val length = text.codePointCount(0, text.length)
                assertTrue("${dir.name}/$file tiene $length caracteres (máx. $max)", length <= max)
            }
        }
    }

    @Test
    fun `cada idioma tiene las novedades de la versión actual`() {
        val gradle = File("build.gradle.kts").readText()
        val versionCode = Regex("""versionCode = (\d+)""").find(gradle)!!.groupValues[1]
        for (dir in locales) {
            val changelog = File(dir, "changelogs/$versionCode.txt")
            assertTrue("Falta ${dir.name}/changelogs/$versionCode.txt", changelog.exists())
            val text = changelog.readText().trimEnd('\n')
            assertTrue("${dir.name}: las novedades pasan de 500 caracteres", text.codePointCount(0, text.length) <= 500)
        }
    }

    @Test
    fun `cada idioma tiene icono, imagen destacada y capturas`() {
        for (dir in locales) {
            val screenshots = (1..4).map { "phoneScreenshots/$it.jpg" }
            for (image in screenshots + "icon.png" + "featureGraphic.jpg") {
                assertTrue("Falta ${dir.name}/images/$image", File(dir, "images/$image").exists())
            }
        }
    }

    @Test
    fun `la ficha avisa de que la app no es de LG`() {
        for (dir in locales) {
            assertTrue("${dir.name}: falta el aviso de marca", dir.text("full_description.txt").contains("LG Electronics"))
        }
    }
}
