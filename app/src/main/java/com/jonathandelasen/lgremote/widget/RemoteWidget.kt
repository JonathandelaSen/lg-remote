package com.jonathandelasen.lgremote.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.jonathandelasen.lgremote.BuildConfig
import com.jonathandelasen.lgremote.MainActivity
import com.jonathandelasen.lgremote.R
import com.jonathandelasen.lgremote.ir.IrRemote
import com.jonathandelasen.lgremote.ir.LgKey
import com.jonathandelasen.lgremote.ui.KeyFace
import com.jonathandelasen.lgremote.ui.Palette

/** El widget: pinta sus botones y emite el código del que se toca, sin abrir la app. */
class RemoteWidget : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_KEY) return super.onReceive(context, intent)
        val key = LgKey.entries.find { it.name == intent.data?.schemeSpecificPart } ?: return
        // En este mismo hilo: Android puede cerrar el proceso en cuanto se sale de aquí.
        IrRemote(context, executor = Runnable::run).send(key)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        val store = WidgetStore(context)
        for (id in widgetIds) {
            val options = manager.getAppWidgetOptions(id)
            manager.updateAppWidget(id, views(context, store[id], widthDp(options), heightDp(options)))
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        widgetId: Int,
        newOptions: Bundle,
    ) {
        val store = WidgetStore(context)
        manager.updateAppWidget(widgetId, views(context, store[widgetId], widthDp(newOptions), heightDp(newOptions)))
    }

    override fun onDeleted(context: Context, widgetIds: IntArray) = WidgetStore(context).remove(widgetIds)

    /** Después de esto Android llama a [onUpdate] con los identificadores nuevos. */
    override fun onRestored(context: Context, oldWidgetIds: IntArray, newWidgetIds: IntArray) =
        WidgetStore(context).rename(oldWidgetIds, newWidgetIds)

    companion object {
        private const val ACTION_KEY = "com.jonathandelasen.lgremote.KEY"

        fun widthDp(options: Bundle?): Int = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) ?: 0
        fun heightDp(options: Bundle?): Int = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT) ?: 0

        fun views(context: Context, buttons: WidgetButtons, widthDp: Int = 0, heightDp: Int = 0): RemoteViews {
            // Sin infrarrojos, todos los botones abren la app, que explica por qué no funcionan: Android no deja
            // avisar desde el widget. La versión de debug no lo hace, para poder probarlos en el emulador.
            val canSend = IrRemote(context).available || BuildConfig.DEBUG
            val columns = buttons.columnsFor(widthDp, heightDp)
            val rows = buttons.rows(columns)
            val cellWidthDp = if (widthDp > 0) (widthDp - 10) / columns else 60
            val labelScale = if (cellWidthDp < 54) 0.85f else 1f
            val widget = RemoteViews(context.packageName, R.layout.widget)
            widget.removeAllViews(R.id.widget_rows)
            for (rowKeys in rows) {
                val row = RemoteViews(context.packageName, R.layout.widget_row)
                for (key in rowKeys) row.addView(R.id.widget_row, keyViews(context, key, canSend, labelScale))
                repeat(columns - rowKeys.size) {
                    row.addView(R.id.widget_row, RemoteViews(context.packageName, R.layout.widget_key_spacer))
                }
                widget.addView(R.id.widget_rows, row)
            }
            return widget
        }

        private fun keyViews(context: Context, key: LgKey?, canSend: Boolean, labelScale: Float): RemoteViews {
            val face = KeyFace.of(key)
            return RemoteViews(context.packageName, R.layout.widget_key).apply {
                setInt(R.id.widget_key_background, "setColorFilter", face.color.toArgb())
                if (face.icon != null) {
                    setImageViewResource(R.id.widget_key_icon, face.icon)
                    setInt(R.id.widget_key_icon, "setColorFilter", Palette.OnKey.toArgb())
                } else {
                    setViewVisibility(R.id.widget_key_icon, View.GONE)
                }
                if (face.label != null) {
                    setTextViewText(R.id.widget_key_label, face.label)
                    setTextColor(R.id.widget_key_label, Palette.OnKey.toArgb())
                    // En dp y no en sp: el hueco lo fija el launcher y con letra grande no cabría.
                    setTextViewTextSize(R.id.widget_key_label, TypedValue.COMPLEX_UNIT_DIP, face.labelSize * labelScale)
                } else {
                    setViewVisibility(R.id.widget_key_label, View.GONE)
                }
                setContentDescription(R.id.widget_key, face.description?.let(context::getString) ?: face.label)
                setOnClickPendingIntent(R.id.widget_key, clickIntent(context, key.takeIf { canSend }))
            }
        }

        private fun clickIntent(context: Context, key: LgKey?): PendingIntent {
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            if (key == null) {
                val open = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return PendingIntent.getActivity(context, 0, open, flags)
            }
            // La tecla va en `data`: los extras no cuentan para distinguir un PendingIntent de otro.
            val press = Intent(ACTION_KEY, Uri.fromParts("lgkey", key.name, null), context, RemoteWidget::class.java)
                .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            return PendingIntent.getBroadcast(context, 0, press, flags)
        }
    }
}
