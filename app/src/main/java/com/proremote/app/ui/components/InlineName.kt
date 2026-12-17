package com.proremote.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.proremote.app.ui.theme.SignalOrange

@Composable
fun InlineName(
    name: String,
    onRename: (String) -> Unit,
    textStyle: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    var editing by remember(name) { mutableStateOf(false) }
    var draft by remember(name) { mutableStateOf(name) }
    var hadFocus by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    fun commit() {
        if (!editing) return
        editing = false
        hadFocus = false
        val clean = draft.trim()
        if (clean.isNotEmpty() && clean != name) onRename(clean)
        focusManager.clearFocus()
    }

    if (!editing) {
        Text(
            text = name,
            style = textStyle,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier.clickable {
                draft = name
                editing = true
            }
        )
    } else {
        BasicTextField(
            value = draft,
            onValueChange = { draft = it.take(24) },
            singleLine = true,
            textStyle = textStyle.copy(color = color),
            cursorBrush = SolidColor(SignalOrange),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { commit() }),
            modifier = modifier
                .focusRequester(focusRequester)
                .onFocusChanged { state ->
                    if (state.isFocused) {
                        hadFocus = true
                    } else if (hadFocus) {
                        commit()
                    }
                }
                .background(color.copy(alpha = 0.08f), MaterialTheme.shapes.small)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (draft.isEmpty()) {
                        Text(name, style = textStyle, color = color.copy(alpha = 0.4f))
                    }
                    inner()
                }
            }
        )
        LaunchedEffect(Unit) { focusRequester.requestFocus() }
    }
}
