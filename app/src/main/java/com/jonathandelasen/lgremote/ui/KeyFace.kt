package com.jonathandelasen.lgremote.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.jonathandelasen.lgremote.R
import com.jonathandelasen.lgremote.ir.LgKey

/**
 * Cómo se ve un botón suelto, en el widget y al configurarlo: [icon], [label] o los dos, sobre [color].
 * [description] es su nombre para el lector de pantalla; si es `null`, se lee [label].
 */
data class KeyFace(
    @param:DrawableRes val icon: Int? = null,
    val label: String? = null,
    @param:StringRes val description: Int? = null,
    val color: Color = Palette.Key,
) {
    /** Tamaño de [label]: pequeño si acompaña a un icono, grande si es solo un número. */
    val labelSize: Float
        get() = when {
            icon != null -> 11f
            label.orEmpty().length <= 2 -> 20f
            else -> 13f
        }

    companion object {
        /** `null` es el botón que abre la app. */
        fun of(key: LgKey?): KeyFace = when (key) {
            null -> KeyFace(RemoteIcons.OpenApp, description = R.string.open_app)

            LgKey.POWER -> KeyFace(RemoteIcons.Power, description = R.string.power, color = Palette.Power)
            LgKey.INPUT -> KeyFace(RemoteIcons.Input, "INPUT")
            LgKey.HDMI_1 -> KeyFace(RemoteIcons.Input, "HDMI 1")
            LgKey.HDMI_2 -> KeyFace(RemoteIcons.Input, "HDMI 2")
            LgKey.HDMI_3 -> KeyFace(RemoteIcons.Input, "HDMI 3")
            LgKey.HDMI_4 -> KeyFace(RemoteIcons.Input, "HDMI 4")
            LgKey.TV_RADIO -> KeyFace(label = "TV/RAD")
            LgKey.MUTE -> KeyFace(RemoteIcons.Mute, description = R.string.mute)

            LgKey.VOL_UP -> KeyFace(RemoteIcons.Plus, "VOL", R.string.volume_up)
            LgKey.VOL_DOWN -> KeyFace(RemoteIcons.Minus, "VOL", R.string.volume_down)
            LgKey.CH_UP -> KeyFace(RemoteIcons.Up, "P", R.string.channel_up)
            LgKey.CH_DOWN -> KeyFace(RemoteIcons.Down, "P", R.string.channel_down)

            LgKey.UP -> KeyFace(RemoteIcons.Up, description = R.string.up)
            LgKey.DOWN -> KeyFace(RemoteIcons.Down, description = R.string.down)
            LgKey.LEFT -> KeyFace(RemoteIcons.Left, description = R.string.left)
            LgKey.RIGHT -> KeyFace(RemoteIcons.Right, description = R.string.right)
            LgKey.OK -> KeyFace(label = "OK", color = Palette.KeyStrong)
            LgKey.BACK -> KeyFace(RemoteIcons.Back, description = R.string.back)
            LgKey.EXIT -> KeyFace(RemoteIcons.Exit, description = R.string.exit)
            LgKey.MENU -> KeyFace(RemoteIcons.Home, description = R.string.menu)
            LgKey.Q_MENU -> KeyFace(label = "Q.MENU")
            LgKey.INFO -> KeyFace(RemoteIcons.Info, "INFO")
            LgKey.GUIDE -> KeyFace(label = "GUIDE")

            LgKey.NUM_0, LgKey.NUM_1, LgKey.NUM_2, LgKey.NUM_3, LgKey.NUM_4,
            LgKey.NUM_5, LgKey.NUM_6, LgKey.NUM_7, LgKey.NUM_8, LgKey.NUM_9,
            -> KeyFace(label = LgKey.digits.indexOf(key).toString())
            LgKey.LIST -> KeyFace(label = "LIST")
            LgKey.Q_VIEW -> KeyFace(label = "Q.VIEW")

            LgKey.RED -> KeyFace(description = R.string.red_button, color = Palette.Red)
            LgKey.GREEN -> KeyFace(description = R.string.green_button, color = Palette.Green)
            LgKey.YELLOW -> KeyFace(description = R.string.yellow_button, color = Palette.Yellow)
            LgKey.BLUE -> KeyFace(description = R.string.blue_button, color = Palette.Blue)

            LgKey.FAV -> KeyFace(label = "FAV")
            LgKey.RATIO -> KeyFace(label = "RATIO")
            LgKey.THREE_D -> KeyFace(label = "3D")
            LgKey.AV_MODE -> KeyFace(label = "AV MODE")
            LgKey.SUBTITLE -> KeyFace(label = "SUBT.")
            LgKey.TEXT -> KeyFace(label = "TEXT")

            LgKey.REWIND -> KeyFace(RemoteIcons.Rewind, description = R.string.rewind)
            LgKey.PLAY -> KeyFace(RemoteIcons.Play, description = R.string.play)
            LgKey.PAUSE -> KeyFace(RemoteIcons.Pause, description = R.string.pause)
            LgKey.STOP -> KeyFace(RemoteIcons.Stop, description = R.string.stop)
            LgKey.FAST_FORWARD -> KeyFace(RemoteIcons.FastForward, description = R.string.fast_forward)
        }
    }
}
