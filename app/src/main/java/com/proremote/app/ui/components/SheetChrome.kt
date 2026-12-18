package com.proremote.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.proremote.app.ui.theme.Ink
import com.proremote.app.ui.theme.PaperLight

@Composable
fun SheetDragHandle() {
    Box(
        Modifier
            .padding(top = 10.dp, bottom = 8.dp)
            .width(42.dp)
            .height(4.dp)
            .clip(CircleShape)
            .background(Ink.copy(alpha = 0.18f))
    )
}

@Composable
fun SheetHeader(
    kicker: String,
    title: String,
    onClose: () -> Unit,
    muted: Boolean,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = kicker,
                style = MaterialTheme.typography.labelSmall,
                color = Ink.copy(alpha = 0.42f)
            )
            Spacer(Modifier.height(3.dp))
            Text(text = title, style = MaterialTheme.typography.headlineLarge)
        }
        Spacer(Modifier.width(10.dp))
        TactileSurface(
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            color = PaperLight,
            muted = muted,
            hapticsEnabled = hapticsEnabled,
            pressedScale = 0.90f,
            onClick = onClose
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = remoteIcon("close"),
                    contentDescription = "Close",
                    tint = Ink,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}
