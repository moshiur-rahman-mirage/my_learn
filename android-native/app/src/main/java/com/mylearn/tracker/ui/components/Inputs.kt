package com.mylearn.tracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo

/**
 * The app's plain text input (React Native's styled TextInput): a bordered box on the page background with a
 * placeholder. [pill] rounds it fully; otherwise it uses the design's medium radius.
 */
@Composable
fun TextInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String = placeholder,
    pill: Boolean = false,
    singleLine: Boolean = true,
    minHeight: Dp = 44.dp,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    /** forms sit their fields on the card colour; inline fields on the page colour */
    filled: Boolean = false,
    fontSize: TextUnit = 15.sp,
    maxLength: Int = Int.MAX_VALUE,
    autoFocus: Boolean = false,
    /** masks the text (RN secureTextEntry) */
    secure: Boolean = false,
    onSubmit: (() -> Unit)? = null
) {
    val c = Tomo.colors
    val focus = remember { FocusRequester() }
    if (autoFocus) LaunchedEffect(Unit) { focus.requestFocus() }
    val shape = RoundedCornerShape(if (pill) 999.dp else Tomo.design.radius.md.dp)
    Box(
        modifier
            .heightIn(min = minHeight)
            .clip(shape)
            .background(if (filled) c.card else c.bg)
            .border(1.dp, c.border, shape)
            .padding(horizontal = if (pill) Space.lg else Space.md, vertical = if (filled) Space.md else 10.dp)
    ) {
        if (value.isEmpty()) Text(placeholder, color = c.faint, fontSize = fontSize, maxLines = if (singleLine) 1 else Int.MAX_VALUE)
        BasicTextField(
            value,
            { onValueChange(it.take(maxLength)) },
            Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = label },
            singleLine = singleLine,
            textStyle = TextStyle(color = c.text, fontSize = fontSize),
            cursorBrush = SolidColor(c.primary),
            keyboardOptions = keyboardOptions,
            visualTransformation = if (secure) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardActions = KeyboardActions(onDone = {
                onSubmit?.invoke()
            }, onGo = { onSubmit?.invoke() }, onSend = { onSubmit?.invoke() }, onSearch = { onSubmit?.invoke() })
        )
    }
}
