package com.rusmotrim.app.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

val LocalIsTvInterface = compositionLocalOf { false }
val LocalIsDesktopApp = compositionLocalOf { false }

val SmotrimCyan = Color(0xFF29B6F6)
val SmotrimBlue = Color(0xFF0288D1)
val SmotrimGold = Color(0xFFFFCA28)
val SmotrimLiveRed = Color(0xFFE53935)
val SmotrimArchiveGreen = Color(0xFF66BB6A)
val SmotrimBgDark = Color(0xFF0B101B)
val SmotrimSurfaceDark = Color(0xFF141C2B)
val SmotrimSurfaceVariant = Color(0xFF1E293D)
val SmotrimCardBorder = Color(0xFF2A3954)
val SmotrimKpOrange = Color(0xFFFF6D00)
val SmotrimImdbYellow = Color(0xFFF5C518)

private val RuSmotrimDarkColorScheme = darkColorScheme(
    primary = SmotrimCyan,
    onPrimary = Color(0xFF001E2F),
    primaryContainer = Color(0xFF093957),
    onPrimaryContainer = Color(0xFFC9ECFF),
    secondary = SmotrimGold,
    onSecondary = Color(0xFF241A00),
    secondaryContainer = Color(0xFF423207),
    onSecondaryContainer = Color(0xFFFFE08A),
    tertiary = SmotrimArchiveGreen,
    background = SmotrimBgDark,
    onBackground = Color(0xFFEAF0FA),
    surface = SmotrimSurfaceDark,
    onSurface = Color(0xFFEAF0FA),
    surfaceVariant = SmotrimSurfaceVariant,
    onSurfaceVariant = Color(0xFFB3C0D6),
)

@Composable
fun RuSmotrimTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RuSmotrimDarkColorScheme,
        content = content,
    )
}

fun Modifier.tvNoSelfFocus(): Modifier = this.focusProperties { canFocus = false }

/**
 * Purely visual highlight for multi-button row containers (creates NO focusable node of its own,
 * so D-Pad Left/Right freely traverses all buttons inside the card while visually lighting up the active row).
 */
fun Modifier.tvRowContainerHighlight(
    shape: Shape = RoundedCornerShape(12.dp),
    borderWidth: Dp = 1.5.dp,
    activeBorderColor: Color = SmotrimCyan,
): Modifier = composed {
    var hasChildFocus by remember { mutableStateOf(false) }
    this
        .onFocusChanged { hasChildFocus = it.hasFocus }
        .then(
            if (hasChildFocus) {
                Modifier.border(width = borderWidth, color = activeBorderColor, shape = shape)
            } else {
                Modifier
            },
        )
}

fun Modifier.tvFocusHighlight(
    shape: Shape = RoundedCornerShape(12.dp),
    borderWidth: Dp = 2.5.dp,
    focusedColor: Color = SmotrimGold,
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    this
        .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
        .then(
            if (isFocused) {
                Modifier.border(width = borderWidth, color = focusedColor, shape = shape)
            } else {
                Modifier
            },
        )
}

fun Modifier.tvCardFocus(
    shape: Shape = RoundedCornerShape(12.dp),
    borderWidth: Dp = 2.5.dp,
    focusedColor: Color = SmotrimGold,
    focusedScale: Float = 1.045f,
    onFocused: (() -> Unit)? = null,
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) focusedScale else 1f,
        animationSpec = tween(durationMillis = 80),
        label = "tvCardScale",
    )
    this
        .zIndex(if (isFocused) 2f else 0f)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .onFocusChanged { state ->
            val now = state.isFocused || state.hasFocus
            if (now && !isFocused) onFocused?.invoke()
            isFocused = now
        }
        .then(
            if (isFocused) {
                Modifier.border(width = borderWidth, color = focusedColor, shape = shape)
            } else {
                Modifier
            },
        )
}

/**
 * D-Pad safe text field: on Android TV (`LocalIsTvInterface && !LocalIsDesktopApp`) opens a clean dialog
 * on OK press so Up/Down/Left/Right never get trapped inside an IME cursor; on Phone/Tablet/Windows 11 renders
 * a standard interactive `OutlinedTextField`.
 */
@Composable
fun TvSafeSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    showInlineClear: Boolean = false,
) {
    val isTv = LocalIsTvInterface.current
    val isDesktop = LocalIsDesktopApp.current

    if (isTv && !isDesktop) {
        var showDialog by remember { mutableStateOf(false) }
        var draft by remember(value, showDialog) { mutableStateOf(value) }
        val fieldMod = if (focusRequester != null) modifier.focusRequester(focusRequester) else modifier
        Surface(
            modifier = fieldMod
                .tvFocusHighlight(RoundedCornerShape(12.dp))
                .clickable {
                    draft = value
                    showDialog = true
                },
            shape = RoundedCornerShape(12.dp),
            color = SmotrimSurfaceVariant,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = SmotrimCyan)
                Text(
                    text = value.ifBlank { placeholder },
                    color = if (value.isBlank()) Color(0xFF8C9BB5) else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(Icons.Filled.Edit, contentDescription = null, tint = Color(0xFF8C9BB5))
            }
        }
        if (showDialog) {
            val dlgFocus = remember { FocusRequester() }
            LaunchedEffect(Unit) { runCatching { dlgFocus.requestFocus() } }
            AlertDialog(
                onDismissRequest = { showDialog = false },
                title = { Text("Поиск по платформе «Смотрим»", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = { Text(placeholder) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    onValueChange(draft)
                                    showDialog = false
                                    onSubmit()
                                },
                            ),
                            modifier = Modifier.fillMaxWidth().focusRequester(dlgFocus),
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onValueChange(draft)
                            showDialog = false
                            onSubmit()
                        },
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                    ) {
                        Text("Найти")
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { showDialog = false },
                        modifier = Modifier.tvFocusHighlight(RoundedCornerShape(20.dp)),
                    ) {
                        Text("Отмена")
                    }
                },
            )
        }
    } else {
        val fieldMod = if (focusRequester != null) modifier.focusRequester(focusRequester) else modifier
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = SmotrimCyan) },
            trailingIcon = if (showInlineClear && value.isNotEmpty()) {
                {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Очистить")
                    }
                }
            } else {
                null
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
            modifier = fieldMod,
        )
    }
}

fun formatDurationSecRu(sec: Int): String {
    if (sec <= 0) return ""
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return when {
        h > 0 -> String.format("%d:%02d:%02d", h, m, s)
        else -> String.format("%d:%02d", m, s)
    }
}

fun formatBytesRu(bytes: Long): String {
    if (bytes <= 0L) return "0 МБ"
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format("%.2f ГБ", mb / 1024.0)
    } else {
        String.format("%.1f МБ", mb)
    }
}
