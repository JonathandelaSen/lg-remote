package com.jonathandelasen.lgremote.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import com.jonathandelasen.lgremote.ui.Palette

/**
 * Elige los botones de un widget. La abre el launcher al colocarlo y, en Android 12+, al mantenerlo
 * pulsado y tocar «Configurar». Si se sale sin guardar, un widget nuevo no se coloca y uno que ya
 * estaba se queda igual.
 */
class WidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        setResult(RESULT_CANCELED, result)
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return finish()

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val manager = AppWidgetManager.getInstance(this)
        val options = manager.getAppWidgetOptions(widgetId)
        val widthDp = RemoteWidget.widthDp(options)
        val heightDp = RemoteWidget.heightDp(options)
        val store = WidgetStore(this)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = Palette.Background, surface = Palette.Background)) {
                WidgetConfigScreen(
                    initial = store[widgetId],
                    widthDp = widthDp,
                    heightDp = heightDp,
                ) { buttons ->
                    store[widgetId] = buttons
                    manager.updateAppWidget(widgetId, RemoteWidget.views(this, buttons, widthDp, heightDp))
                    setResult(RESULT_OK, result)
                    finish()
                }
            }
        }
    }
}
