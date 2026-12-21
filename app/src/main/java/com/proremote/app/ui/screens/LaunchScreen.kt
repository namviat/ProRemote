package com.proremote.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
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
    "Every zone on a D-pad, ring or plus key stores its own IR code. Pick a zone pill in Button Lab first.",
    "Zone dots show what is already learned: a dot on UP but not DOWN means only UP carries a signal.",
    "In Studio, drag a key and let SNAP and GUIDES latch it to the grid, the canvas center or a neighbor.",
    "Select a key in Studio to resize it from the edge grips or rotate it from the handle above.",
    "Tap a key, then drag, resize or rotate its inner icon and text. The quickbar recolors and resizes them.",
    "CORNER SCULPT gives every corner its own radius; EDGE CROP and INNER BEVEL refine the bezel.",
    "Button Lab parses NEC hex, Pronto hex and raw microsecond bursts - paste codes from any IR database.",
    "Capture is zone-scoped: switching the zone pill stops listening, so codes never land on the wrong direction.",
    "ProRemote transmits through built-in consumer IR, a USB-C IR receiver or a 3.5 mm audio-jack receiver.",
    "Hold a directional zone on a live remote to repeat the command; a single tap sends one burst.",
    "Long-press the live canvas for 900 ms to open the remote switcher without leaving your session.",
    "Duplicate a remote as a template, then rename or delete profiles from REMOTES / PRESETS.",
    "Every edit auto-saves through a debounced serialized write - there is no save button to forget.",
    "Layer overlapping keys with BACK, FRONT and DUP; DEL removes the selected key.",
    "Swap chassis finishes - Matte Cream, Anodized Silver, Soft-Touch Black or Brushed Gunmetal - in Studio."
)

/**
 * First-frame launch surface shown only while DataStore has not delivered its
 * initial snapshot yet. It has no timer and no minimum hold: the readiness
 * signal removes it the instant the state is ready.
 */
@Composable
fun LaunchScreen(modifier: Modifier = Modifier) {
    val tip = remember { ProRemoteTips.random() }

    Box(
        modifier = modifier.background(Obsidian),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(172.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(TipAccent.copy(alpha = 0.16f), Color.Transparent)
                            ),
                            CircleShape
                        )
                )
                Box(
                    Modifier
                        .size(124.dp)
                        .clip(CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground_img),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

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
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    letterSpacing = 0.2.sp
                ),
                color = TipInk,
                textAlign = TextAlign.Center
            )
        }
    }
}
