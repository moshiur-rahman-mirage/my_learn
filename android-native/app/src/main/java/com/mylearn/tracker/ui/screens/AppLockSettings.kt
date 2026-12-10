package com.mylearn.tracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.mylearn.tracker.domain.AppLock
import com.mylearn.tracker.domain.LockDelay
import com.mylearn.tracker.platform.AppLockConfig
import com.mylearn.tracker.platform.AppLockStore
import com.mylearn.tracker.platform.PinCheck
import com.mylearn.tracker.ui.components.Icon
import com.mylearn.tracker.ui.components.LocalAlerts
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlinx.coroutines.launch

private const val HELP =
    "Your PIN is never stored, only a salted hash in the phone's secure storage. " +
        "It is not part of backups and restoring one does not change it. " +
        "With \"Immediately\", returning from a file or folder picker or the share sheet also locks the app; " +
        "pick 1 or 5 minutes to avoid that. " +
        "Forgot the PIN? Clearing the app's data removes the lock, and your data with it."

private enum class Flow { ENABLE, DISABLE, CHANGE }

private enum class Step { VERIFY, NEW, CONFIRM }

/** A Material switch in the app's colours (RN's Switch with trackColor true = primary). */
@Composable
fun TomoSwitch(checked: Boolean, onChange: (Boolean) -> Unit, label: String, enabled: Boolean = true) {
    val c = Tomo.colors
    Switch(
        checked,
        onChange,
        Modifier.semantics { contentDescription = label },
        enabled = enabled,
        colors = SwitchDefaults.colors(checkedTrackColor = c.primary, checkedThumbColor = c.primaryText, uncheckedTrackColor = c.track)
    )
}

/** Equal-width choices in a track (RN Segmented). [size] draws a label at its own font size. */
class SegOption<T>(val value: T, val label: String, val icon: String? = null, val size: Int? = null, val a11y: String? = null)

@Composable
fun <T> Segmented(label: String?, value: T, options: List<SegOption<T>>, onChange: (T) -> Unit) {
    val c = Tomo.colors
    Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        if (label != null) Text(label, color = c.text, fontWeight = FontWeight.SemiBold)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(Tomo.design.radius.md.dp)).background(c.track).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (o in options) {
                val on = o.value == value
                Row(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(Tomo.design.radius.sm.dp))
                        .background(if (on) c.card else Color.Transparent)
                        .clickable(role = Role.RadioButton) { onChange(o.value) }
                        .semantics {
                            selected = on
                            if (o.a11y != null) contentDescription = o.a11y
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    if (o.icon != null) Icon(o.icon, 16.dp, if (on) c.primary else c.muted)
                    Text(
                        o.label,
                        color = if (on) c.text else c.muted,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                        fontSize = (o.size ?: 14).sp,
                        lineHeight = ((o.size ?: 14) + 4).sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** Body of the "Privacy / App lock" section in Settings (ui/AppLockSettings.tsx). */
@Composable
fun AppLockSettings() {
    val c = Tomo.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cfg by remember { mutableStateOf<AppLockConfig?>(null) }
    var bio by remember { mutableStateOf(false) }
    var flow by remember { mutableStateOf<Flow?>(null) }
    val refresh: suspend () -> Unit = {
        cfg = AppLockStore.load(context)
        bio = AppLockStore.biometricsAvailable(context)
    }
    LaunchedEffect(Unit) { refresh() }
    val enabled = cfg?.enabled ?: false

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
        Column(Modifier.weight(1f)) {
            Text("App lock", color = c.text, fontWeight = FontWeight.Bold)
            Text(
                "Ask for a PIN${if (bio) " or fingerprint / face" else ""} when Tomo opens. Off by default.",
                color = c.muted,
                fontSize = 12.sp
            )
        }
        TomoSwitch(enabled, { on -> flow = if (on) Flow.ENABLE else Flow.DISABLE }, "App lock", enabled = cfg != null)
    }
    if (enabled) {
        Box(Modifier.heightIn(min = 44.dp).clickable(role = Role.Button) { flow = Flow.CHANGE }, contentAlignment = Alignment.CenterStart) {
            Text("Change PIN", color = c.primary, fontWeight = FontWeight.Bold)
        }
        if (bio) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                Text("Unlock with fingerprint / face", Modifier.weight(1f), color = c.text, fontWeight = FontWeight.SemiBold)
                TomoSwitch(cfg?.biometric ?: false, { on ->
                    scope.launch {
                        if (on && !AppLockStore.authenticateWithBiometrics(context, "Confirm fingerprint / face for Tomo")) return@launch
                        AppLockStore.setBiometric(context, on)
                        refresh()
                    }
                }, "Unlock with fingerprint or face")
            }
        }
        Segmented("Lock after leaving the app", cfg?.delay, LockDelay.entries.map { SegOption<LockDelay?>(it, it.label) }) { d ->
            if (d != null) {
                scope.launch {
                    AppLockStore.setDelay(context, d)
                    refresh()
                }
            }
        }
    }
    Text(HELP, color = c.muted, fontSize = 12.sp)

    flow?.let { f ->
        PinFlow(f, cfg?.biometric == true, onClose = { flow = null }) {
            flow = null
            scope.launch { refresh() }
        }
    }
}

private val PAD_KEYS = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "del")

@Composable
private fun PinFlow(flow: Flow, biometric: Boolean, onClose: () -> Unit, onDone: () -> Unit) {
    val c = Tomo.colors
    val context = LocalContext.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf(if (flow == Flow.ENABLE) Step.NEW else Step.VERIFY) }
    var value by remember { mutableStateOf("") }
    var first by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    val title = when (step) {
        Step.VERIFY -> "Enter current PIN"
        Step.NEW -> if (flow == Flow.CHANGE) "New PIN" else "Set a PIN"
        Step.CONFIRM -> "Confirm PIN"
    }
    val hint = when (step) {
        Step.VERIFY -> if (flow == Flow.DISABLE) "Enter your PIN to turn the lock off." else "Enter your PIN to continue."
        Step.NEW -> "4 to 6 digits."
        Step.CONFIRM -> "Type the same PIN again."
    }

    suspend fun afterVerify() {
        if (flow == Flow.DISABLE) {
            AppLockStore.disable(context)
            onDone()
        } else {
            step = Step.NEW
            value = ""
            error = ""
        }
    }

    fun press(k: String) {
        if (busy) return
        error = ""
        value = if (k == "del") {
            value.dropLast(1)
        } else if (value.length < AppLock.PIN_MAX) {
            value + k
        } else {
            value
        }
    }

    fun next() {
        if (busy) return
        busy = true
        scope.launch {
            try {
                when (step) {
                    Step.VERIFY -> when (val r = AppLockStore.checkPin(context, value)) {
                        PinCheck.Ok -> afterVerify()

                        is PinCheck.Wrong -> {
                            value = ""
                            error = if (r.cooldownMs > 0) {
                                "Too many wrong PINs. Try again in ${AppLock.formatWait(r.cooldownMs)}."
                            } else {
                                "Wrong PIN. ${r.attemptsLeft} tries left before a pause."
                            }
                        }
                    }

                    Step.NEW -> {
                        val err = AppLock.validatePin(value)
                        if (err != null) {
                            error = err
                        } else {
                            first = value
                            value = ""
                            error = ""
                            step = Step.CONFIRM
                        }
                    }

                    Step.CONFIRM -> if (value != first) {
                        error = "The PINs do not match. Start again."
                        value = ""
                        first = ""
                        step = Step.NEW
                    } else {
                        if (flow == Flow.ENABLE) AppLockStore.enable(context, value) else AppLockStore.changePin(context, value)
                        onDone()
                    }
                }
            } catch (_: Exception) {
                alerts.show("App lock", "Could not save the lock settings.")
            } finally {
                busy = false
            }
        }
    }

    Dialog(onDismissRequest = onClose) {
        val shape = RoundedCornerShape(Tomo.design.radius.card.dp)
        Column(
            Modifier.fillMaxWidth().clip(shape).background(c.card).border(1.dp, c.border, shape).padding(Space.lg),
            verticalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            Text(title, color = c.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text(hint, color = c.muted, fontSize = 13.sp)
            // No keyboard here on purpose: with a text field, the first tap on Next/Save only hid the keyboard.
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = Space.sm)
                    .clearAndSetSemantics { contentDescription = "$title, ${value.length} digits entered" },
                horizontalArrangement = Arrangement.spacedBy(Space.md, Alignment.CenterHorizontally)
            ) {
                repeat(maxOf(4, value.length)) { i ->
                    Box(
                        Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(if (i < value.length) c.primary else Color.Transparent)
                            .border(2.dp, c.primary, CircleShape)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                for (row in PAD_KEYS.chunked(3)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.lg), modifier = Modifier.fillMaxWidth()) {
                        for (k in row) {
                            val keyShape = RoundedCornerShape(Tomo.design.radius.md.dp)
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .then(
                                        if (k == "" ||
                                            k == "del"
                                        ) {
                                            Modifier
                                        } else {
                                            Modifier.clip(keyShape).background(c.bg).border(1.dp, c.border, keyShape)
                                        }
                                    )
                                    .then(
                                        if (k == "") {
                                            Modifier
                                        } else {
                                            Modifier.clickable(enabled = !busy, role = Role.Button) { press(k) }
                                                .semantics { contentDescription = if (k == "del") "Delete" else k }
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                when (k) {
                                    "" -> Spacer(Modifier)
                                    "del" -> Icon("backspace-outline", 24.dp, c.muted)
                                    else -> Text(k, color = c.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            if (error.isNotEmpty()) {
                Text(error, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = c.danger, fontSize = 13.sp)
            }
            if (step == Step.VERIFY && biometric) {
                Box(
                    Modifier.heightIn(min = 44.dp).clickable(role = Role.Button) {
                        if (!busy) {
                            busy = true
                            scope.launch {
                                try {
                                    if (AppLockStore.authenticateWithBiometrics(context, "Confirm it is you")) afterVerify()
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    },
                    contentAlignment = Alignment.CenterStart
                ) { Text("Use fingerprint / face", color = c.primary, fontWeight = FontWeight.Bold) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.sm, Alignment.End)) {
                Box(
                    Modifier.heightIn(min = 44.dp).clickable(role = Role.Button, onClick = onClose).padding(horizontal = Space.md),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Cancel", color = c.muted, fontWeight = FontWeight.Bold)
                }
                val can = !busy && value.isNotEmpty()
                Box(
                    Modifier
                        .heightIn(min = 44.dp)
                        .alpha(if (can) 1f else 0.5f)
                        .clickable(enabled = can, role = Role.Button) { next() }
                        .padding(horizontal = Space.md),
                    contentAlignment = Alignment.Center
                ) { Text(if (step == Step.CONFIRM) "Save" else "Next", color = c.primary, fontWeight = FontWeight.ExtraBold) }
            }
        }
    }
}
