package com.proremote.app.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collect
import com.proremote.app.data.AppSettings
import com.proremote.app.data.RemoteProfile
import com.proremote.app.ui.components.TactileSurface
import com.proremote.app.ui.components.remoteButtonShape
import com.proremote.app.ui.components.remoteIcon
import com.proremote.app.ui.theme.Cream
import com.proremote.app.ui.theme.Hairline
import com.proremote.app.ui.theme.Ink
import com.proremote.app.ui.theme.Paper
import com.proremote.app.ui.theme.SignalOrange
import com.proremote.app.ui.theme.style
import kotlin.math.absoluteValue
import kotlin.math.min

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RemoteSwitcherOverlay(
    profiles: List<RemoteProfile>,
    activeProfileId: String,
    settings: AppSettings,
    onSelectProfile: (String) -> Unit,
    onCreateRemote: () -> Unit,
    onDismiss: () -> Unit
) {
    val initialPage = profiles.indexOfFirst { it.id == activeProfileId }.coerceAtLeast(0)
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { profiles.size + 1 }
    )
    val haptic = LocalHapticFeedback.current

    val fling = PagerDefaults.flingBehavior(
        state = pagerState,
        pagerSnapDistance = PagerSnapDistance.atMost(3),
        decayAnimationSpec = exponentialDecay(frictionMultiplier = 0.35f),
        snapAnimationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessLow
        )
    )

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF171612),
                        Color(0xFF23221D),
                        Color(0xFF11100D)
                    )
                )
            )
            .clickable(onClick = onDismiss)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 20.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "REMOTE DECK",
                        style = MaterialTheme.typography.labelSmall,
                        color = Cream.copy(alpha = 0.38f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "SWITCHER",
                        style = MaterialTheme.typography.headlineLarge,
                        color = Cream
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Cream.copy(alpha = 0.10f))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = remoteIcon("close"),
                        contentDescription = "Close switcher",
                        tint = Cream,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 54.dp),
                pageSpacing = 14.dp,
                flingBehavior = fling,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(392.dp)
            ) { page ->
                val offset = (
                    (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    ).absoluteValue.coerceAtMost(1f)
                val scale = 1f - offset * 0.16f
                val alpha = 1f - offset * 0.32f

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                            translationY = offset * 16.dp.toPx()
                            shadowElevation = (1f - offset) * 18.dp.toPx()
                            shape = RoundedCornerShape(36.dp)
                        }
                ) {
                    if (page < profiles.size) {
                        WatchFaceCard(
                            profile = profiles[page],
                            active = profiles[page].id == activeProfileId,
                            onClick = { onSelectProfile(profiles[page].id) }
                        )
                    } else {
                        NewRemoteCard(
                            settings = settings,
                            onClick = onCreateRemote
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(profiles.size + 1) { index ->
                    Box(
                        modifier = Modifier
                            .size(if (index == pagerState.currentPage) 18.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (index == pagerState.currentPage) {
                                    SignalOrange
                                } else {
                                    Cream.copy(alpha = 0.22f)
                                }
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun WatchFaceCard(
    profile: RemoteProfile,
    active: Boolean,
    onClick: () -> Unit
) {
    val style = profile.chassis.style()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(36.dp))
            .background(
                Brush.linearGradient(
                    listOf(style.shell, style.top, style.bottom)
                )
            )
            .border(
                width = if (active) 2.dp else 1.dp,
                color = if (active) SignalOrange else style.shellEdge,
                shape = RoundedCornerShape(36.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MiniRemote(
            profile = profile,
            style = style,
            modifier = Modifier.weight(1f)
        )

        Spacer(Modifier.height(12.dp))
        Text(
            text = profile.name,
            style = MaterialTheme.typography.titleLarge,
            color = style.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = "${profile.buttons.size} KEYS · " +
                profile.chassis.name.replace(Regex("([A-Z])"), " $1").trim().uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = style.ink.copy(alpha = 0.42f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MiniRemote(
    profile: RemoteProfile,
    style: com.proremote.app.ui.theme.ChassisStyle,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(listOf(style.top, style.bottom))
            )
            .border(1.dp, style.shellEdge.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
            .drawBehind {
                val step = 9f
                var x = 0f
                while (x < size.width) {
                    var y = 0f
                    while (y < size.height) {
                        drawCircle(
                            color = style.gridDot.copy(alpha = 0.7f),
                            radius = 0.8f,
                            center = Offset(x, y)
                        )
                        y += step
                    }
                    x += step
                }
            }
            .padding(8.dp)
    ) {
        val scale = min(maxWidth.value / 360f, maxHeight.value / 560f)
        profile.buttons.take(18).forEach { button ->
            val shape = remoteButtonShape(button)
            Box(
                modifier = Modifier
                    .offset(x = (button.x * scale).dp, y = (button.y * scale).dp)
                    .width((button.width * scale).coerceAtLeast(5f).dp)
                    .height((button.height * scale).coerceAtLeast(5f).dp)
                    .rotate(button.rotation)
                    .clip(shape)
                    .background(Color(button.color))
                    .border(0.6.dp, Color.White.copy(alpha = 0.24f), shape)
                    .drawBehind {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.20f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.10f)
                                )
                            )
                        )
                    }
            )
        }
    }
}

@Composable
private fun NewRemoteCard(settings: AppSettings, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(36.dp))
            .background(Cream.copy(alpha = 0.055f))
            .border(
                width = 1.5.dp,
                color = Cream.copy(alpha = 0.18f),
                shape = RoundedCornerShape(36.dp)
            )
            .clickable(onClick = onClick)
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        TactileSurface(
            modifier = Modifier.size(102.dp),
            shape = CircleShape,
            color = SignalOrange,
            muted = settings.muted,
            hapticsEnabled = settings.hapticsEnabled,
            onClick = onClick
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = remoteIcon("plus"),
                    contentDescription = "Create remote",
                    tint = Ink,
                    modifier = Modifier.size(38.dp)
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = "+ NEW REMOTE",
            style = MaterialTheme.typography.titleLarge,
            color = Cream,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = "BUILD A BLANK HARDWARE CANVAS",
            style = MaterialTheme.typography.labelSmall,
            color = Cream.copy(alpha = 0.42f),
            textAlign = TextAlign.Center
        )
    }
}
