package com.jonathandelasen.lgremote.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jonathandelasen.lgremote.R
import com.jonathandelasen.lgremote.ir.LgKey
import com.jonathandelasen.lgremote.ui.KeyFace
import com.jonathandelasen.lgremote.ui.KeyIcon
import com.jonathandelasen.lgremote.ui.KeyLabel
import com.jonathandelasen.lgremote.ui.Palette

private val Gap = 8.dp

/** Lo que se puede poner en cada hueco: abrir la app o cualquier tecla. */
private val choices: List<LgKey?> = listOf(null) + LgKey.entries

/** Arriba, el widget tal como va a quedar; abajo, los botones que se pueden poner en el hueco elegido. */
@Composable
fun WidgetConfigScreen(
    initial: WidgetButtons,
    widthDp: Int = 0,
    heightDp: Int = 0,
    onSave: (WidgetButtons) -> Unit,
) {
    // Como texto, para que sobreviva a girar el móvil.
    var encoded by rememberSaveable { mutableStateOf(initial.encode()) }
    val initialSelected = initial.keys.indexOf(LgKey.HDMI_1).takeIf { it >= 0 } ?: 0
    var selected by rememberSaveable { mutableIntStateOf(initialSelected) }
    val buttons = WidgetButtons.decode(encoded)
    val safeSelected = selected.coerceIn(0, buttons.keys.lastIndex)
    val previewColumns = buttons.columnsFor(widthDp, heightDp)

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier.fillMaxSize().background(Palette.Background),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                stringResource(R.string.widget_title),
                color = Palette.OnKey,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(stringResource(R.string.widget_hint), color = Palette.Muted, fontSize = 14.sp)

            Box(
                Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Palette.Panel)
                    .heightIn(max = 220.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(Gap),
            ) {
                KeyGrid(
                    keys = buttons.keys,
                    columns = previewColumns,
                    isSelected = { it == safeSelected },
                    onTap = { selected = it },
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(Gap),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                ActionButton(
                    label = stringResource(R.string.widget_remove),
                    enabled = buttons.keys.size > 1,
                    modifier = Modifier.weight(1f),
                ) {
                    val next = buttons.withoutAt(safeSelected)
                    encoded = next.encode()
                    selected = safeSelected.coerceAtMost(next.keys.lastIndex)
                }
                Text(
                    "${buttons.keys.size}",
                    color = Palette.Muted,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
                ActionButton(
                    label = stringResource(R.string.widget_add),
                    enabled = buttons.keys.size < WidgetButtons.MAX_SIZE,
                    modifier = Modifier.weight(1f),
                ) {
                    val nextKey = choices.firstOrNull { it !in buttons.keys } ?: LgKey.OK
                    val next = buttons.plus(nextKey)
                    encoded = next.encode()
                    selected = next.keys.lastIndex
                }
            }

            Box(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                KeyGrid(
                    keys = choices,
                    columns = WidgetButtons.COLUMNS,
                    isSelected = { choices[it] == buttons.keys[safeSelected] },
                    onTap = { encoded = buttons.with(safeSelected, choices[it]).encode() },
                )
            }

            SaveButton { onSave(buttons) }
        }
    }
}

/** De izquierda a derecha también en árabe, como el mando y como el widget. */
@Composable
private fun KeyGrid(
    keys: List<LgKey?>,
    columns: Int,
    isSelected: (Int) -> Boolean,
    onTap: (Int) -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(verticalArrangement = Arrangement.spacedBy(Gap)) {
            for (row in keys.indices.chunked(columns.coerceAtLeast(1))) {
                Row(horizontalArrangement = Arrangement.spacedBy(Gap)) {
                    for (i in row) {
                        KeyCell(KeyFace.of(keys[i]), isSelected(i), Modifier.weight(1f)) { onTap(i) }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun KeyCell(face: KeyFace, isSelected: Boolean, modifier: Modifier, onTap: () -> Unit) {
    val name = face.description?.let { stringResource(it) } ?: face.label.orEmpty()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(54.dp)
            .clip(Palette.KeyShape)
            .background(face.color)
            .border(2.dp, if (isSelected) Palette.OnKey else Color.Transparent, Palette.KeyShape)
            .clickable(role = Role.Button, onClick = onTap)
            .semantics {
                contentDescription = name
                selected = isSelected
            },
    ) {
        if (face.icon != null) KeyIcon(face.icon, size = 22.dp)
        if (face.label != null) KeyLabel(face.label, size = face.labelSize.sp)
    }
}

@Composable
private fun ActionButton(label: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(42.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(Palette.KeyShape)
            .background(Palette.Key)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) { KeyLabel(label, size = 14.sp) }
}

@Composable
private fun SaveButton(onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(Palette.KeyShape)
            .background(Palette.Blue)
            .clickable(role = Role.Button, onClick = onClick),
    ) { KeyLabel(stringResource(R.string.save), size = 16.sp, color = Color.White) }
}
