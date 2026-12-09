package com.mylearn.tracker.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.mylearn.tracker.domain.AppLock
import com.mylearn.tracker.platform.AppLockStore
import com.mylearn.tracker.platform.PinCheck
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class LockState { LOADING, LOCKED, UNLOCKED }

/**
 * Wraps the whole app (mobile/src/ui/AppLock.tsx). When the lock is on it covers everything at cold start and when
 * the app returns from the background after the chosen delay. The lock screen is a full-screen dialog (so it also
 * sits above any sheet or alert that was open) over an opaque cover, and the content underneath is hidden from touch
 * and screen readers.
 */
@Composable
fun AppLockGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(LockState.LOADING) }
    val backgroundedAt = remember { arrayOf<Long?>(null) }

    LaunchedEffect(Unit) {
        state = if (AppLockStore.load(context).enabled) LockState.LOCKED else LockState.UNLOCKED
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (backgroundedAt[0] == null) backgroundedAt[0] = System.currentTimeMillis()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        val at = backgroundedAt[0]
        backgroundedAt[0] = null
        if (at != null && !AppLockStore.isBiometricPromptOpen()) {
            scope.launch {
                val cfg = AppLockStore.load(context)
                if (cfg.enabled && AppLock.shouldLockAfterBackground(cfg.delay, at, System.currentTimeMillis())) state = LockState.LOCKED
            }
        }
    }

    val covered = state != LockState.UNLOCKED
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().then(if (covered) Modifier.clearAndSetSemantics { } else Modifier)) { content() }
        if (covered) {
            // an opaque cover that also swallows every touch
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Tomo.colors.bg)
                    .clickable(interactionSource = null, indication = null) {}
            )
        }
        if (state == LockState.LOCKED) {
            Dialog(
                onDismissRequest = {},
                properties = DialogProperties(
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false,
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false
                )
            ) {
                LockScreen {
                    backgroundedAt[0] = null
                    state = LockState.UNLOCKED
                }
            }
        }
    }
}

private val KEYS = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "bio", "0", "del")

@Composable
private fun LockScreen(onUnlock: () -> Unit) {
    val context = LocalContext.current
    val c = Tomo.colors
    val scope = rememberCoroutineScope()
    var pinLength by remember { mutableIntStateOf(4) }
    var biometric by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var until by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var busy by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }
    val reduce = reduceMotion()

    fun tryBiometric() {
        scope.launch { if (AppLockStore.authenticateWithBiometrics(context, "Unlock Tomo")) onUnlock() }
    }

    LaunchedEffect(Unit) {
        val cfg = AppLockStore.load(context)
        pinLength = cfg.pin?.length ?: 4
        biometric = cfg.biometric
        until = cfg.lockedUntil
        // give the window a moment to settle before the system prompt appears
        if (cfg.biometric) {
            delay(350)
            tryBiometric()
        }
    }
    LaunchedEffect(until) {
        while (System.currentTimeMillis() < until) {
            now = System.currentTimeMillis()
            delay(500)
        }
        now = System.currentTimeMillis()
    }

    val waitMs = maxOf(0L, until - now)
    val waiting = waitMs > 0

    fun wiggle() {
        scope.launch {
            shake.snapTo(0f)
            if (!reduce) for (v in listOf(10f, -10f, 8f, -8f, 4f, 0f)) shake.animateTo(v, tween(50))
        }
    }

    fun submit(value: String) {
        scope.launch {
            busy = true
            try {
                when (val r = AppLockStore.checkPin(context, value)) {
                    PinCheck.Ok -> onUnlock()

                    is PinCheck.Wrong -> {
                        wiggle()
                        pin = ""
                        if (r.cooldownMs > 0) {
                            val t = System.currentTimeMillis()
                            now = t
                            until = t + r.cooldownMs
                            message = "Too many wrong PINs."
                        } else {
                            message = "Wrong PIN. ${r.attemptsLeft} ${if (r.attemptsLeft == 1) "try" else "tries"} left before a pause."
                        }
                    }
                }
            } finally {
                busy = false
            }
        }
    }

    fun press(k: String) {
        if (busy || waiting) return
        when (k) {
            "bio" -> tryBiometric()

            "del" -> pin = pin.dropLast(1)

            else -> {
                if (pin.length >= minOf(pinLength, AppLock.PIN_MAX)) return
                val next = pin + k
                pin = next
                message = ""
                if (next.length == pinLength) submit(next)
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .safeDrawingPadding()
            .padding(top = Space.xl, bottom = Space.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.md)) {
            Icon("lock-closed", 36.dp, c.primary)
            Text("Tomo is locked", color = c.text, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                if (waiting) "Try again in ${AppLock.formatWait(waitMs)}" else message.ifEmpty { "Enter your PIN" },
                Modifier
                    .heightIn(min = 36.dp)
                    .padding(horizontal = Space.xl)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                color = if (waiting || message.isNotEmpty()) c.danger else c.muted,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Row(Modifier.graphicsLayer { translationX = shake.value * density }, horizontalArrangement = Arrangement.spacedBy(Space.lg)) {
                repeat(pinLength) { i ->
                    Box(
                        Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .border(2.dp, if (message.isNotEmpty() && pin.isEmpty()) c.danger else c.primary, CircleShape)
                            .background(if (i < pin.length) c.primary else Color.Transparent)
                    )
                }
            }
        }

        FlowRow(
            Modifier
                .width(288.dp)
                .graphicsLayer { alpha = if (waiting) 0.4f else 1f },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(Space.md),
            maxItemsInEachRow = 3
        ) {
            for (k in KEYS) {
                if (k == "bio" && !biometric) {
                    Box(Modifier.size(84.dp, 64.dp))
                    continue
                }
                val plain = k == "bio" || k == "del"
                val label = when (k) {
                    "bio" -> "Unlock with fingerprint or face"
                    "del" -> "Delete last digit"
                    else -> k
                }
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val shape = RoundedCornerShape(Tomo.design.radius.lg.dp)
                Box(
                    Modifier
                        .size(84.dp, 64.dp)
                        .clip(shape)
                        .background(
                            if (plain) {
                                Color.Transparent
                            } else if (pressed) {
                                c.track
                            } else {
                                c.card
                            }
                        )
                        .then(if (plain) Modifier else Modifier.border(1.dp, c.border, shape))
                        .clickable(interaction, indication = null) { press(k) }
                        .semantics {
                            role = Role.Button
                            contentDescription = label
                        },
                    contentAlignment = Alignment.Center
                ) {
                    when (k) {
                        "bio" -> Icon("finger-print", 30.dp, c.primary)
                        "del" -> Icon("backspace-outline", 26.dp, c.muted)
                        else -> Text(k, color = c.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
