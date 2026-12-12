package com.hm.share

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// SVG icons (24x24 viewBox, 2px round stroke). Each string is a standard SVG path "d" value.
private fun svg(name: String, d: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(d),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    ).build()

object Ic {
    val Send = svg("send", "M22 2L11 13 M22 2l-7 20-4-9-9-4z")
    val Download = svg("download", "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4 M7 10l5 5 5-5 M12 15V3")
    val Folder = svg("folder", "M22 19a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h5l2 3h9a2 2 0 0 1 2 2z")
    val Back = svg("back", "M19 12H5 M12 19l-7-7 7-7")
    val Forward = svg("forward", "M5 12h14 M12 5l7 7-7 7")
    val Check = svg("check", "M20 6L9 17l-5-5")
    val Close = svg("close", "M18 6L6 18 M6 6l12 12")
    val Video = svg("video", "M23 7l-7 5 7 5V7z M3 5h11a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z")
    val Image = svg("image", "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z M8.5 8.5a1.5 1.5 0 1 1-3 0 1.5 1.5 0 0 1 3 0z M21 15l-5-5L5 21")
    val Music = svg("music", "M9 18V5l12-2v13 M6 21a3 3 0 1 0 0-6 3 3 0 0 0 0 6z M18 19a3 3 0 1 0 0-6 3 3 0 0 0 0 6z")
    val Apps = svg("apps", "M3 3h7v7H3z M14 3h7v7h-7z M14 14h7v7h-7z M3 14h7v7H3z")
    val File = svg("file", "M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z M14 2v6h6")
    val Monitor = svg("monitor", "M4 3h16a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z M8 21h8 M12 17v4")
    val Phone = svg("phone", "M7 2h10a2 2 0 0 1 2 2v16a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2z M12 18h.01")
    val Wifi = svg("wifi", "M5 12.55a11 11 0 0 1 14.08 0 M1.42 9a16 16 0 0 1 21.16 0 M8.53 16.11a6 6 0 0 1 6.95 0 M12 20h.01")
    val Globe = svg("globe", "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20z M2 12h20 M12 2a15.3 15.3 0 0 1 4 10 15.3 15.3 0 0 1-4 10 15.3 15.3 0 0 1-4-10 15.3 15.3 0 0 1 4-10z")
    val Scan = svg("scan", "M3 7V5a2 2 0 0 1 2-2h2 M17 3h2a2 2 0 0 1 2 2v2 M21 17v2a2 2 0 0 1-2 2h-2 M7 21H5a2 2 0 0 1-2-2v-2 M7 12h10")
    val Power = svg("power", "M18.36 6.64a9 9 0 1 1-12.73 0 M12 2v10")
    val Share = svg("share", "M18 8a3 3 0 1 0 0-6 3 3 0 0 0 0 6z M6 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z M18 22a3 3 0 1 0 0-6 3 3 0 0 0 0 6z M8.59 13.51l6.83 3.98 M15.41 6.51l-6.82 3.98")
    val Gear = svg("gear", "M19.29 10.72 L22.13 10.85 L22.13 13.15 L19.29 13.28 L18.06 16.24 L19.98 18.35 L18.35 19.98 L16.24 18.06 L13.28 19.29 L13.15 22.13 L10.85 22.13 L10.72 19.29 L7.76 18.06 L5.65 19.98 L4.02 18.35 L5.94 16.24 L4.71 13.28 L1.87 13.15 L1.87 10.85 L4.71 10.72 L5.94 7.76 L4.02 5.65 L5.65 4.02 L7.76 5.94 L10.72 4.71 L10.85 1.87 L13.15 1.87 L13.28 4.71 L16.24 5.94 L18.35 4.02 L19.98 5.65 L18.06 7.76z M15 12a3 3 0 1 1-6 0 3 3 0 0 1 6 0z")
    val Sun = svg("sun", "M12 17a5 5 0 1 0 0-10 5 5 0 0 0 0 10z M12 1v2 M12 21v2 M4.22 4.22l1.42 1.42 M18.36 18.36l1.42 1.42 M1 12h2 M21 12h2 M4.22 19.78l1.42-1.42 M18.36 5.64l1.42-1.42")
    val Clock = svg("clock", "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20z M12 6v6l4 2")
    val Search = svg("search", "M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16z M21 21l-4.35-4.35")
    val Trash = svg("trash", "M3 6h18 M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6 M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2 M10 11v6 M14 11v6")
    val Info = svg("info", "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20z M12 16v-4 M12 8h.01")
    val Help = svg("help", "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20z M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3 M12 17h.01")
    val Filter = svg("filter", "M22 3H2l8 9.46V19l4 2v-8.54z")
    val Dots = svg("dots", "M12 5h.01 M12 12h.01 M12 19h.01")
    val Home = svg("home", "M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z M9 22V12h6v10")
    val Qr = svg("qr", "M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h3v3h-3z M20 14v.01 M14 20h.01 M20 20h.01 M17.5 17.5h3")
    val Play = svg("play", "M6 4l14 8-14 8z")
    val Edit = svg("edit", "M12 20h9 M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4z")
    val Users = svg("users", "M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2 M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M23 21v-2a4 4 0 0 0-3-3.87 M16 3.13a4 4 0 0 1 0 7.75")
    val Chevron = svg("chevron", "M9 18l6-6-6-6")
    val Shield = svg("shield", "M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z")
    val Broom = svg("broom", "M19 3l-8 8 M13 9l2 2 M4 20c3 0 6-1 8-4l-4-4c-3 2-4 5-4 8z")
    val Lock = svg("lock", "M5 11h14a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2z M7 11V7a5 5 0 0 1 10 0v4")
}
