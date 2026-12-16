package com.proremote.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Favorite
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
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.ui.graphics.vector.ImageVector

data class RemoteIcon(
    val key: String,
    val label: String,
    val vector: ImageVector
)

val RemoteIconLibrary: List<RemoteIcon> = listOf(
    RemoteIcon("power", "POWER", Icons.Rounded.PowerSettingsNew),
    RemoteIcon("input", "INPUT", Icons.Rounded.Input),
    RemoteIcon("volume", "VOLUME", Icons.Rounded.VolumeUp),
    RemoteIcon("vol_up", "VOL +", Icons.Rounded.VolumeUp),
    RemoteIcon("vol_down", "VOL −", Icons.Rounded.VolumeDown),
    RemoteIcon("mute", "MUTE", Icons.Rounded.VolumeOff),
    RemoteIcon("home", "HOME", Icons.Rounded.Home),
    RemoteIcon("back", "BACK", Icons.Rounded.ArrowBack),
    RemoteIcon("menu", "MENU", Icons.Rounded.Menu),
    RemoteIcon("settings", "SETUP", Icons.Rounded.Settings),
    RemoteIcon("play", "PLAY", Icons.Rounded.PlayArrow),
    RemoteIcon("pause", "PAUSE", Icons.Rounded.Pause),
    RemoteIcon("next", "NEXT", Icons.Rounded.SkipNext),
    RemoteIcon("previous", "PREV", Icons.Rounded.SkipPrevious),
    RemoteIcon("tv", "TV", Icons.Rounded.Tv),
    RemoteIcon("channels", "CHANNELS", Icons.Rounded.Tv),
    RemoteIcon("guide", "GUIDE", Icons.Rounded.Menu),
    RemoteIcon("source", "SOURCE", Icons.Rounded.Input),
    RemoteIcon("up", "UP", Icons.Rounded.KeyboardArrowUp),
    RemoteIcon("down", "DOWN", Icons.Rounded.KeyboardArrowDown),
    RemoteIcon("left", "LEFT", Icons.Rounded.KeyboardArrowLeft),
    RemoteIcon("right", "RIGHT", Icons.Rounded.KeyboardArrowRight),
    RemoteIcon("ok", "OK", Icons.Rounded.RadioButtonChecked),
    RemoteIcon("dpad", "D-PAD", Icons.Rounded.GridOn),
    RemoteIcon("movie", "MOVIE", Icons.Rounded.Movie),
    RemoteIcon("music", "MUSIC", Icons.Rounded.MusicNote),
    RemoteIcon("captions", "CAPTIONS", Icons.Rounded.Subtitles),
    RemoteIcon("aspect", "ASPECT", Icons.Rounded.AspectRatio),
    RemoteIcon("exit", "EXIT", Icons.Rounded.ExitToApp),
    RemoteIcon("refresh", "REFRESH", Icons.Rounded.Refresh),
    RemoteIcon("bolt", "QUICK", Icons.Rounded.Bolt),
    RemoteIcon("favorite", "FAVORITE", Icons.Rounded.Favorite),
    RemoteIcon("star", "STAR", Icons.Rounded.Star),
    RemoteIcon("audio", "AUDIO", Icons.Rounded.GraphicEq),
    RemoteIcon("headphones", "HEADPHONES", Icons.Rounded.Headphones),
    RemoteIcon("usb", "USB", Icons.Rounded.Usb),
    RemoteIcon("grid", "GRID", Icons.Rounded.GridOn),
    RemoteIcon("palette", "COLOR", Icons.Rounded.Palette),
    RemoteIcon("drag", "DRAG", Icons.Rounded.DragIndicator),
    RemoteIcon("more", "MORE", Icons.Rounded.MoreVert),
    RemoteIcon("dropdown", "DOWN", Icons.Rounded.ArrowDropDown),
    RemoteIcon("check", "CHECK", Icons.Rounded.Check),
    RemoteIcon("close", "CLOSE", Icons.Rounded.Close),
    RemoteIcon("delete", "DELETE", Icons.Rounded.Delete),
    RemoteIcon("edit", "EDIT", Icons.Rounded.Edit),
    RemoteIcon("info", "INFO", Icons.Rounded.Info)
)

fun remoteIcon(key: String): ImageVector {
    return RemoteIconLibrary.firstOrNull { it.key == key }?.vector ?: Icons.Rounded.RadioButtonChecked
}
