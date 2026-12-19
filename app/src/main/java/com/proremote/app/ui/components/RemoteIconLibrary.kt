package com.proremote.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Input
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.ui.graphics.vector.ImageVector

data class RemoteSymbol(
    val key: String,
    val label: String,
    val category: String,
    val vector: ImageVector? = null,
    val glyph: String? = null
)

object SymbolCategory {
    const val POWER = "POWER"
    const val NAVIGATION = "NAVIGATION"
    const val MEDIA = "MEDIA"
    const val SYSTEM = "SYSTEM"
    const val NUMBERS = "NUMBERS"

    val all = listOf(POWER, NAVIGATION, MEDIA, SYSTEM, NUMBERS)
}

val RemoteIconLibrary: List<RemoteSymbol> = buildList {
    add(RemoteSymbol("power", "POWER", SymbolCategory.POWER, Icons.Rounded.PowerSettingsNew))
    add(RemoteSymbol("input", "SOURCE / INPUT", SymbolCategory.POWER, Icons.Rounded.Input))
    add(RemoteSymbol("mute", "MUTE", SymbolCategory.POWER, Icons.Rounded.VolumeOff))
    add(RemoteSymbol("vol_up", "VOLUME +", SymbolCategory.POWER, Icons.Rounded.VolumeUp))
    add(RemoteSymbol("vol_down", "VOLUME −", SymbolCategory.POWER, Icons.Rounded.VolumeDown))
    add(RemoteSymbol("volume", "VOLUME", SymbolCategory.POWER, Icons.Rounded.VolumeUp))
    add(RemoteSymbol("ch_up", "CHANNEL ^", SymbolCategory.POWER, Icons.Rounded.KeyboardArrowUp))
    add(RemoteSymbol("ch_down", "CHANNEL v", SymbolCategory.POWER, Icons.Rounded.KeyboardArrowDown))

    add(RemoteSymbol("up", "UP", SymbolCategory.NAVIGATION, Icons.Rounded.KeyboardArrowUp))
    add(RemoteSymbol("down", "DOWN", SymbolCategory.NAVIGATION, Icons.Rounded.KeyboardArrowDown))
    add(RemoteSymbol("left", "LEFT", SymbolCategory.NAVIGATION, Icons.Rounded.KeyboardArrowLeft))
    add(RemoteSymbol("right", "RIGHT", SymbolCategory.NAVIGATION, Icons.Rounded.KeyboardArrowRight))
    add(RemoteSymbol("ok", "OK / ENTER", SymbolCategory.NAVIGATION, Icons.Rounded.RadioButtonChecked))
    add(RemoteSymbol("back", "BACK / RETURN", SymbolCategory.NAVIGATION, Icons.Rounded.ArrowBack))
    add(RemoteSymbol("home", "HOME", SymbolCategory.NAVIGATION, Icons.Rounded.Home))
    add(RemoteSymbol("menu", "MENU", SymbolCategory.NAVIGATION, Icons.Rounded.Menu))
    add(RemoteSymbol("dpad", "D-PAD", SymbolCategory.NAVIGATION, Icons.Rounded.GridOn))

    add(RemoteSymbol("play", "PLAY", SymbolCategory.MEDIA, Icons.Rounded.PlayArrow))
    add(RemoteSymbol("pause", "PAUSE", SymbolCategory.MEDIA, Icons.Rounded.Pause))
    add(RemoteSymbol("stop", "STOP", SymbolCategory.MEDIA, Icons.Rounded.Stop))
    add(RemoteSymbol("rewind", "REWIND", SymbolCategory.MEDIA, Icons.Rounded.FastRewind))
    add(RemoteSymbol("fast_forward", "FAST FORWARD", SymbolCategory.MEDIA, Icons.Rounded.FastForward))
    add(RemoteSymbol("record", "RECORD", SymbolCategory.MEDIA, Icons.Rounded.FiberManualRecord))
    add(RemoteSymbol("previous", "PREVIOUS", SymbolCategory.MEDIA, Icons.Rounded.SkipPrevious))
    add(RemoteSymbol("next", "NEXT", SymbolCategory.MEDIA, Icons.Rounded.SkipNext))

    add(RemoteSymbol("settings", "SETTINGS / GEAR", SymbolCategory.SYSTEM, Icons.Rounded.Settings))
    add(RemoteSymbol("guide", "GUIDE / EPG", SymbolCategory.SYSTEM, Icons.Rounded.Tv))
    add(RemoteSymbol("info", "INFO (i)", SymbolCategory.SYSTEM, Icons.Rounded.Info))
    add(RemoteSymbol("captions", "SUBTITLES / CC", SymbolCategory.SYSTEM, Icons.Rounded.Subtitles))
    add(RemoteSymbol("mic", "VOICE MIC", SymbolCategory.SYSTEM, Icons.Rounded.Mic))
    add(RemoteSymbol("aspect", "ASPECT RATIO", SymbolCategory.SYSTEM, Icons.Rounded.AspectRatio))
    add(RemoteSymbol("tv", "TV", SymbolCategory.SYSTEM, Icons.Rounded.Tv))
    add(RemoteSymbol("source", "SOURCE", SymbolCategory.SYSTEM, Icons.Rounded.Input))
    add(RemoteSymbol("audio", "AUDIO", SymbolCategory.SYSTEM, Icons.Rounded.GraphicEq))
    add(RemoteSymbol("headphones", "HEADPHONES", SymbolCategory.SYSTEM, Icons.Rounded.Headphones))
    add(RemoteSymbol("usb", "USB", SymbolCategory.SYSTEM, Icons.Rounded.Usb))
    add(RemoteSymbol("movie", "MOVIE", SymbolCategory.SYSTEM, Icons.Rounded.Movie))
    add(RemoteSymbol("music", "MUSIC", SymbolCategory.SYSTEM, Icons.Rounded.MusicNote))
    add(RemoteSymbol("favorite", "FAVORITE", SymbolCategory.SYSTEM, Icons.Rounded.Favorite))
    add(RemoteSymbol("star", "STAR", SymbolCategory.SYSTEM, Icons.Rounded.Star))
    add(RemoteSymbol("bolt", "QUICK ACTION", SymbolCategory.SYSTEM, Icons.Rounded.Bolt))
    add(RemoteSymbol("refresh", "REFRESH", SymbolCategory.SYSTEM, Icons.Rounded.Refresh))
    add(RemoteSymbol("exit", "EXIT", SymbolCategory.SYSTEM, Icons.Rounded.ExitToApp))

    for (digit in 0..9) {
        add(
            RemoteSymbol(
                key = "digit_$digit",
                label = "DIGIT $digit",
                category = SymbolCategory.NUMBERS,
                glyph = digit.toString()
            )
        )
    }
}

val UtilityIcons: List<RemoteSymbol> = listOf(
    RemoteSymbol("plus", "ADD", "UTILITY", Icons.Rounded.Add),
    RemoteSymbol("grid", "GRID", "UTILITY", Icons.Rounded.GridOn),
    RemoteSymbol("palette", "COLOR", "UTILITY", Icons.Rounded.Palette),
    RemoteSymbol("drag", "DRAG", "UTILITY", Icons.Rounded.DragIndicator),
    RemoteSymbol("more", "MORE", "UTILITY", Icons.Rounded.MoreVert),
    RemoteSymbol("dropdown", "DOWN", "UTILITY", Icons.Rounded.ArrowDropDown),
    RemoteSymbol("check", "CHECK", "UTILITY", Icons.Rounded.Check),
    RemoteSymbol("copy", "COPY", "UTILITY", Icons.Rounded.ContentCopy),
    RemoteSymbol("close", "CLOSE", "UTILITY", Icons.Rounded.Close),
    RemoteSymbol("sensor", "IR SENSOR", "UTILITY", Icons.Rounded.Sensors),
    RemoteSymbol("delete", "DELETE", "UTILITY", Icons.Rounded.Delete),
    RemoteSymbol("edit", "EDIT", "UTILITY", Icons.Rounded.Edit)
)

fun remoteSymbol(key: String): RemoteSymbol? =
    RemoteIconLibrary.firstOrNull { it.key == key } ?: UtilityIcons.firstOrNull { it.key == key }

fun remoteIcon(key: String): ImageVector =
    remoteSymbol(key)?.vector ?: Icons.Rounded.RadioButtonChecked

fun remoteGlyph(key: String): String? = remoteSymbol(key)?.glyph
