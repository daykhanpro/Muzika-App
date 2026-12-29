package tm.partsez.player

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

private fun nodes(d: String) = PathParser().parsePathString(d).toNodes()

private fun icon(name: String, line: String, fill: String = "", width: Float = 2f): ImageVector {
    val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
    if (fill.isNotEmpty()) b.addPath(nodes(fill), fill = SolidColor(Color.White))
    b.addPath(
        nodes(line), stroke = SolidColor(Color.White), strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round
    )
    return b.build()
}

object Ikon {
    val play by lazy { icon("play", "M8,5.5L18.5,12L8,18.5z", "M8,5.5L18.5,12L8,18.5z") }
    val pause by lazy { icon("pause", "M8.5,5.5V18.5M15.5,5.5V18.5") }
    val previous by lazy { icon("previous", "M18,6L9,12L18,18zM6,6V18", "M18,6L9,12L18,18z") }
    val next by lazy { icon("next", "M6,6L15,12L6,18zM18,6V18", "M6,6L15,12L6,18z") }
    val shuffle by lazy { icon("shuffle", "M3,7H6C11,7 13,17 18,17H20M3,17H6C8,17 9.3,15.6 10.3,14M13.7,10C14.7,8.400 16,7 18,7H20M18,4.5L20.500,7L18,9.500M18,14.500L20.500,17L18,19.500") }
    val repeat by lazy { icon("repeat", "M4,12V11C4,8.800 5.800,7 8,7H19M16.500,4L19.500,7L16.500,10M20,12V13C20,15.200 18.200,17 16,17H5M7.500,14L4.500,17L7.500,20") }
    val repeat_one by lazy { icon("repeat_one", "M4,12V11C4,8.800 5.800,7 8,7H19M16.500,4L19.500,7L16.500,10M20,12V13C20,15.200 18.200,17 16,17H5M7.500,14L4.500,17L7.500,20M11,10.500L12.500,9.800V14.500") }
    val heart by lazy { icon("heart", "M12,20C12,20 3.5,15 3.5,8.9C3.5,6.2 5.6,4.2 8.1,4.2C9.8,4.2 11.2,5.1 12,6.5C12.8,5.1 14.2,4.2 15.9,4.2C18.4,4.2 20.5,6.2 20.5,8.9C20.5,15 12,20 12,20z") }
    val heart_filled by lazy { icon("heart_filled", "M12,20C12,20 3.5,15 3.5,8.9C3.5,6.2 5.6,4.2 8.1,4.2C9.8,4.2 11.2,5.1 12,6.5C12.8,5.1 14.2,4.2 15.9,4.2C18.4,4.2 20.5,6.2 20.5,8.9C20.5,15 12,20 12,20z", "M12,20C12,20 3.5,15 3.5,8.9C3.5,6.2 5.6,4.2 8.1,4.2C9.8,4.2 11.2,5.1 12,6.5C12.8,5.1 14.2,4.2 15.9,4.2C18.4,4.2 20.5,6.2 20.5,8.9C20.5,15 12,20 12,20z") }
    val queue by lazy { icon("queue", "M4,6H20M4,11H14M4,16H11M19,17V11L21.500,12.500M15,17a2,2 0 1,0 4,0a2,2 0 1,0 -4,0z") }
    val lyrics by lazy { icon("lyrics", "M5,4H19Q21,4 21,6V15Q21,17 19,17H11L6,20.500V17H5Q3,17 3,15V6Q3,4 5,4zM7,9H17M7,12.500H13") }
    val equalizer by lazy { icon("equalizer", "M6,4V9M6,15V20M12,4V13M12,19V20M18,4V5M18,11V20M3.5,12a2.5,2.5 0 1,0 5.0,0a2.5,2.5 0 1,0 -5.0,0zM9.5,16a2.5,2.5 0 1,0 5.0,0a2.5,2.5 0 1,0 -5.0,0zM15.5,8a2.5,2.5 0 1,0 5.0,0a2.5,2.5 0 1,0 -5.0,0z") }
    val settings by lazy { icon("settings", "M4,7H12M18,7H20M4,17H6M12,17H20M12,7a3,3 0 1,0 6,0a3,3 0 1,0 -6,0zM6,17a3,3 0 1,0 6,0a3,3 0 1,0 -6,0z") }
    val check by lazy { icon("check", "M5,12.5L10,17.5L19,7", width = 2.5f) }
    val collapse by lazy { icon("collapse", "M6,9L12,15L18,9") }
    val search by lazy { icon("search", "M4.0,10.5a6.5,6.5 0 1,0 13.0,0a6.5,6.5 0 1,0 -13.0,0zM15.500,15.500L20,20") }
    val close by lazy { icon("close", "M6,6L18,18M18,6L6,18") }
    val more by lazy { icon("more", "M12,5V5.100M12,12V12.100M12,19V19.100", width = 2.5f) }
    val sort by lazy { icon("sort", "M7,4V20M3.500,16.500L7,20L10.500,16.500M13,6H20M13,11H18M13,16H16") }
    val playlist_add by lazy { icon("playlist_add", "M4,6H18M4,11H18M4,16H10M17,14V20M14,17H20") }
    val share by lazy { icon("share", "M3.5,12a2.5,2.5 0 1,0 5.0,0a2.5,2.5 0 1,0 -5.0,0zM14.5,6a2.5,2.5 0 1,0 5.0,0a2.5,2.5 0 1,0 -5.0,0zM14.5,18a2.5,2.5 0 1,0 5.0,0a2.5,2.5 0 1,0 -5.0,0zM8.300,10.800L14.700,7.200M8.300,13.200L14.700,16.800") }
    val delete by lazy { icon("delete", "M4,7H20M9,7V4H15V7M6,7L7,20H17L18,7M10,11V16M14,11V16") }
    val timer by lazy { icon("timer", "M4,13a8,8 0 1,0 16,0a8,8 0 1,0 -16,0zM12,9V13L15,15M9,2.500H15") }
    val ringtone by lazy { icon("ringtone", "M6,16V10C6,6.700 8.700,4 12,4C15.300,4 18,6.700 18,10V16L20,18H4zM10,21H14") }
    val folder by lazy { icon("folder", "M3,7Q3,5 5,5H9L11,7.500H19Q21,7.500 21,9.500V17Q21,19 19,19H5Q3,19 3,17z") }
    val album by lazy { icon("album", "M3,12a9,9 0 1,0 18,0a9,9 0 1,0 -18,0zM9.5,12a2.5,2.5 0 1,0 5.0,0a2.5,2.5 0 1,0 -5.0,0z") }
    val theme by lazy { icon("theme", "M8,4L3,8L5.5,11L7,10V20H17V10L18.5,11L21,8L16,4Q12,8 8,4z") }
    val music by lazy { icon("music", "M9,18V6L19,4V16M4.0,18a2.5,2.5 0 1,0 5.0,0a2.5,2.5 0 1,0 -5.0,0zM14.0,16a2.5,2.5 0 1,0 5.0,0a2.5,2.5 0 1,0 -5.0,0z") }
}
