package com.mylearn.tracker.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontWeight
import com.mylearn.tracker.ui.theme.Tomo

/** A button of an alert; [destructive] shows it in the danger colour, [cancel] marks the one that just closes. */
data class AlertButton(val text: String, val destructive: Boolean = false, val cancel: Boolean = false, val onClick: () -> Unit = {})

/** Shows one alert at a time (React Native's Alert.alert). */
class Alerts {
    internal var current: Triple<String, String?, List<AlertButton>>? by mutableStateOf(null)

    fun show(title: String, message: String? = null, buttons: List<AlertButton> = listOf(AlertButton("OK"))) {
        current = Triple(title, message, buttons)
    }

    /** "Are you sure" with a Cancel and one action. */
    fun confirm(title: String, message: String?, action: String, destructive: Boolean = false, onConfirm: () -> Unit) =
        show(title, message, listOf(AlertButton("Cancel", cancel = true), AlertButton(action, destructive, onClick = onConfirm)))
}

val LocalAlerts = staticCompositionLocalOf<Alerts> { error("No Alerts") }

/** Provides [LocalAlerts] to [content] and draws the alert that is showing. */
@Composable
fun AlertHost(content: @Composable () -> Unit) {
    val alerts = remember { Alerts() }
    CompositionLocalProvider(LocalAlerts provides alerts) {
        content()
        val shown = alerts.current
        if (shown != null) {
            val (title, message, buttons) = shown
            val c = Tomo.colors
            val dismiss = { alerts.current = null }
            val confirm = buttons.lastOrNull { !it.cancel } ?: buttons.last()
            val others = buttons.filter { it !== confirm }
            AlertDialog(
                onDismissRequest = {
                    dismiss()
                    buttons.firstOrNull { it.cancel }?.onClick?.invoke()
                },
                containerColor = c.card,
                titleContentColor = c.text,
                textContentColor = c.muted,
                title = { Text(title, fontWeight = FontWeight.Bold) },
                text = message?.let { { Text(it) } },
                confirmButton = {
                    TextButton({
                        dismiss()
                        confirm.onClick()
                    }) { Text(confirm.text, color = if (confirm.destructive) c.danger else c.primary, fontWeight = FontWeight.Bold) }
                },
                dismissButton = if (others.isEmpty()) {
                    null
                } else {
                    {
                        others.forEach { b ->
                            TextButton({
                                dismiss()
                                b.onClick()
                            }) { Text(b.text, color = if (b.destructive) c.danger else c.muted) }
                        }
                    }
                }
            )
        }
    }
}
