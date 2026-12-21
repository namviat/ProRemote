package com.proremote.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proremote.app.R

private val Obsidian = Color(0xFF141518)
private val TipSilver = Color(0xFF9BA1A8)
private val TipInk = Color(0xFFF3EDE2)
private val TipAccent = Color(0xFFF0542B)

/** Curated from the features that actually ship in ProRemote. */
internal val ProRemoteTips = listOf(
    "Each zone on a D-pad or ring key stores its own IR code. Pick the zone pill first.",
    "Zone dots mark learned directions - a dot on UP means only UP has a signal.",
    "Drag keys in Studio; SNAP and GUIDES latch them to the grid, center or neighbors.",
    "Select a key to resize from the edge grips or rotate from the handle above.",
    "Tap a key, then drag, resize or rotate its inner icon and text. The quickbar does the rest.",
    "CORNER SCULPT gives every corner its own radius; EDGE CROP and INNER BEVEL refine the bezel.",
    "Paste NEC hex, Pronto hex or raw microsecond bursts - Button Lab parses them all.",
    "Capture is zone-scoped: switching zones stops listening, so codes never land wrong.",
    "Transmit through built-in IR, a USB-C receiver or a 3.5 mm audio-jack receiver.",
    "Hold a directional zone to repeat; a single tap sends one burst.",
    "Long-press the live canvas for 900 ms to open the remote switcher.",
    "Duplicate a remote as a template, then rename or delete profiles in REMOTES / PRESETS.",
    "Every edit auto-saves through a debounced serialized write - no save button to forget.",
    "Layer keys with BACK, FRONT and DUP; DEL removes the selected key.",
    "Swap chassis finishes in Studio - Matte Cream, Silver, Black or Gunmetal."
)

/**
 * First-frame launch surface shown only while DataStore has not delivered its
 * initial snapshot yet. It has no timer and no minimum hold: the readiness
 * signal removes it the instant the state is ready.
 *
 * The icon is pinned to the exact center of the screen and uses the same
 * circular mask, asset and size as the Android 12+ system splash, so the
 * handoff between the OS splash and this surface is invisible. The tip sits
 * in its own bottom-aligned layer and can never shift the icon.
 */
@Composable
fun LaunchScreen(modifier: Modifier = Modifier) {
    val tip = remember { ProRemoteTips.random() }

    Box(modifier = modifier.fillMaxSize().background(Obsidian)) {
        // Centered splash icon - identical mask, asset and position to the OS splash.
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(160.dp)
                    .clip(CircleShape)
                    // Matches the 6% inset of drawable/ic_launcher_foreground used
                    // by the system splash, so the rendered content is identical.
                    .padding(9.6.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground_img),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Independent bottom layer: the tip never affects the icon's position.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 64.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .width(14.dp)
                            .height(2.dp)
                            .background(TipAccent.copy(alpha = 0.8f))
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "STUDIO TIP",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 1.8.sp
                        ),
                        color = TipSilver
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = tip,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        letterSpacing = 0.2.sp
                    ),
                    color = TipInk,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
