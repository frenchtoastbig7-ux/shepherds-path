package com.sovereignedge.shepherdspath.ui.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import com.sovereignedge.shepherdspath.data.Atlas
import com.sovereignedge.shepherdspath.data.Kind
import com.sovereignedge.shepherdspath.data.Outline
import com.sovereignedge.shepherdspath.data.Regions
import kotlin.math.sin

// ---------- The map's palette: dark ink on bone, a deep violet sea, crimson marks ----------

internal val PARCHMENT = Color(0xFFE3D5BC)
private val PARCHMENT_LIGHT = Color(0xFFEDE2CD)
private val PARCHMENT_EDGE = Color(0xFF8C6E5A)
internal val INK = Color(0xFF1C1418)
internal val SEA = Color(0xFF3A2A3E)
private val SEA_DEEP = Color(0xFF2A1E2E)
private val HIGHLAND = Color(0xFFCFC2AE)
private val ROOFS = Color(0xFFB3262E)

/** What each kind of entry looks like as a pin: muted, like the icons on a worn map. */
internal fun kindColor(kind: Kind): Color = when (kind) {
    Kind.MISSION -> Color(0xFFD8323C)
    Kind.SIDE -> Color(0xFFE8DCC4)
    Kind.FOLLOWER -> Color(0xFFE0B64F)
    Kind.DOCTRINE -> Color(0xFFC9A0DC)
    Kind.TAROT -> Color(0xFFE6C36A)
    Kind.RELIC -> Color(0xFF7FB0A4)
    Kind.FLEECE -> Color(0xFFF2EEE6)
    Kind.WEAPON -> Color(0xFFC8553D)
    Kind.STRUCTURE -> Color(0xFFB59A7A)
    Kind.POI -> Color(0xFF9DB7D9)
    Kind.REFERENCE -> Color.White
}

/**
 * The map's rectangle inside a canvas of [size], with width over height of [aspect]: as large as fits and centred, or
 * with [cover] as small as still covers the whole canvas (the region maps, which the player pans around).
 */
internal fun mapRect(size: Size, aspect: Float, cover: Boolean = false): Rect {
    val fitWidth = minOf(size.width, size.height * aspect)
    val width = if (cover) maxOf(size.width, size.height * aspect) else fitWidth
    val height = width / aspect
    return Rect(Offset((size.width - width) / 2, (size.height - height) / 2), Size(width, height))
}

/**
 * Where the drawn map sits on the canvas. At [zoom] 1 with the focus at the centre the map fits (the world map) or
 * covers the screen (a region map, [cover]). Because every shape is placed through [at], line widths and text stay
 * the same size while the geometry grows.
 */
/** How far the map can be pinched in. */
internal const val MAX_ZOOM = 7f

/** How far the world map can be pinched out: a little past the whole map, so it sits in some open sea. */
internal const val MIN_ZOOM = 0.8f

internal data class MapCamera(
    val canvas: Size,
    val zoom: Float,
    val focusX: Float,
    val focusY: Float,
    val aspect: Float = Regions.ASPECT,
    val cover: Boolean = false,
) {
    private val rect = mapRect(canvas, aspect, cover)
    private val centre get() = Offset(canvas.width / 2f, canvas.height / 2f)

    fun at(point: Pair<Float, Float>) = centre + Offset((point.first - focusX) * rect.width * zoom, (point.second - focusY) * rect.height * zoom)

    /** The smallest zoom allowed: a region map always covers the screen. */
    private val floor get() = if (cover) 1f else MIN_ZOOM

    /**
     * The camera after a pinch or drag: zoomed by [factor] about [centroid] (so the spot under the fingers stays put)
     * and moved by [pan]. Zoom is kept between the floor and [MAX_ZOOM].
     */
    fun moved(centroid: Offset, pan: Offset, factor: Float): MapCamera {
        val next = (zoom * factor).coerceIn(floor, MAX_ZOOM)
        // At or past the whole world map there is nowhere to pan to, so the map stays centred.
        if (!cover && next <= 1f) return copy(zoom = next, focusX = 0.5f, focusY = 0.5f)
        val (mx, my) = toMap(centroid)
        val anchor = centroid + pan - centre
        return copy(zoom = next, focusX = mx - anchor.x / (rect.width * next), focusY = my - anchor.y / (rect.height * next)).clamped()
    }

    /**
     * Keeps the focus where the map still covers the screen: on a region map, never past its edges; on the world map,
     * further the more it is zoomed in.
     */
    fun clamped(): MapCamera {
        val halfX = if (cover) canvas.width / (rect.width * zoom) / 2f else 0.5f / zoom
        val halfY = if (cover) canvas.height / (rect.height * zoom) / 2f else 0.5f / zoom
        fun clamp(v: Float, half: Float) = if (half >= 0.5f) 0.5f else v.coerceIn(half, 1f - half)
        return copy(focusX = clamp(focusX, halfX), focusY = clamp(focusY, halfY))
    }

    /** A canvas point as fractions of the drawing. */
    fun toMap(point: Offset): Pair<Float, Float> {
        val local = point - centre
        return (local.x / (rect.width * zoom) + focusX) to (local.y / (rect.height * zoom) + focusY)
    }
}

/**
 * A path through [points], rounded with Catmull-Rom curves so a few dozen hand-placed points read as a coastline
 * or a road rather than a polygon.
 */
private fun smooth(points: Outline, closed: Boolean, place: (Pair<Float, Float>) -> Offset): Path {
    val p = points.map(place)
    val n = p.size
    fun get(i: Int) = if (closed) p[Math.floorMod(i, n)] else p[i.coerceIn(0, n - 1)]
    return Path().apply {
        moveTo(p[0].x, p[0].y)
        for (i in 0 until if (closed) n else n - 1) {
            val a = get(i - 1); val b = get(i); val c = get(i + 1); val d = get(i + 2)
            val c1 = b + (c - a) / 6f
            val c2 = c - (d - b) / 6f
            cubicTo(c1.x, c1.y, c2.x, c2.y, c.x, c.y)
        }
        if (closed) close()
    }
}

internal fun inside(polygon: Outline, x: Float, y: Float): Boolean {
    var hit = false
    var j = polygon.lastIndex
    for (i in polygon.indices) {
        val (xi, yi) = polygon[i]
        val (xj, yj) = polygon[j]
        if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) hit = !hit
        j = i
    }
    return hit
}

/** A small pseudo-random wobble from a grid position, so hand-drawn symbols don't line up like wallpaper. */
private fun jitter(i: Int, j: Int, salt: Int): Float = (sin((i * 12.9898f + j * 78.233f + salt * 37.719f)) * 43758.547f).let { it - kotlin.math.floor(it) } - 0.5f

/**
 * Calls [mark] for points on a screen-space grid of [step] that fall inside [polygon] (in map coordinates), with a
 * little wobble so the marks look drawn by hand. Used for mountains, trees and marsh tufts.
 */
private fun DrawScope.scatter(polygon: Outline, camera: MapCamera, step: Float, salt: Int, mark: DrawScope.(Offset) -> Unit) {
    val corners = polygon.map { camera.at(it) }
    val left = corners.minOf { it.x }.coerceAtLeast(-step)
    val right = corners.maxOf { it.x }.coerceAtMost(size.width + step)
    val top = corners.minOf { it.y }.coerceAtLeast(-step)
    val bottom = corners.maxOf { it.y }.coerceAtMost(size.height + step)
    if (right <= left || bottom <= top) return
    var row = 0
    var y = top
    while (y <= bottom) {
        var col = 0
        var x = left + if (row % 2 == 0) 0f else step / 2
        while (x <= right) {
            val spot = Offset(x + jitter(col, row, salt) * step * 0.5f, y + jitter(row, col, salt) * step * 0.4f)
            val (mx, my) = camera.toMap(spot)
            if (inside(polygon, mx, my)) mark(spot)
            x += step
            col++
        }
        y += step * 0.8f
        row++
    }
}

/** A mountain as a mapmaker draws it: a peak with its shaded side. */
private fun DrawScope.peak(at: Offset, size: Float) {
    val left = at + Offset(-size, size * 0.6f)
    val top = at + Offset(0f, -size * 0.7f)
    val right = at + Offset(size, size * 0.6f)
    drawPath(Path().apply { moveTo(top.x, top.y); lineTo(right.x, right.y); lineTo(at.x + size * 0.15f, right.y); close() }, INK.copy(alpha = 0.22f))
    drawLine(INK.copy(alpha = 0.7f), left, top, 1.1.dp.toPx(), StrokeCap.Round)
    drawLine(INK.copy(alpha = 0.7f), top, right, 1.1.dp.toPx(), StrokeCap.Round)
}

/** A tree as a mapmaker draws a wood: a little pine, ink outline over a shaded side. */
private fun DrawScope.tree(at: Offset, size: Float) {
    val top = at + Offset(0f, -size * 1.6f)
    val left = at + Offset(-size, size * 0.4f)
    val right = at + Offset(size, size * 0.4f)
    drawPath(Path().apply { moveTo(top.x, top.y); lineTo(right.x, right.y); lineTo(at.x, right.y); close() }, INK.copy(alpha = 0.25f))
    drawPath(Path().apply { moveTo(left.x, left.y); lineTo(top.x, top.y); lineTo(right.x, right.y) }, INK.copy(alpha = 0.6f), style = Stroke(0.9.dp.toPx()))
    drawLine(INK.copy(alpha = 0.6f), at + Offset(0f, size * 0.4f), at + Offset(0f, size * 1.1f), 0.9.dp.toPx())
}

private fun DrawScope.tuft(at: Offset, size: Float) {
    drawLine(INK.copy(alpha = 0.45f), at + Offset(-size, 0f), at + Offset(size, 0f), 0.9.dp.toPx(), StrokeCap.Round)
    drawLine(INK.copy(alpha = 0.45f), at + Offset(-size * 0.4f, 0f), at + Offset(-size * 0.6f, -size * 0.8f), 0.8.dp.toPx(), StrokeCap.Round)
    drawLine(INK.copy(alpha = 0.45f), at, at + Offset(0f, -size), 0.8.dp.toPx(), StrokeCap.Round)
    drawLine(INK.copy(alpha = 0.45f), at + Offset(size * 0.4f, 0f), at + Offset(size * 0.6f, -size * 0.8f), 0.8.dp.toPx(), StrokeCap.Round)
}

/** One house seen from above: a red roof with an ink edge and a ridge line. */
private fun DrawScope.roof(at: Offset, size: Float) {
    val box = Rect(at - Offset(size, size * 0.7f), Size(size * 2, size * 1.4f))
    drawRect(ROOFS, box.topLeft, box.size)
    drawRect(INK.copy(alpha = 0.85f), box.topLeft, box.size, style = Stroke(0.7.dp.toPx()))
    drawLine(INK.copy(alpha = 0.6f), Offset(box.left, at.y), Offset(box.right, at.y), 0.6.dp.toPx())
}

/** Old parchment: lighter in the middle, browned towards the edges of the screen. */
private fun DrawScope.parchment() {
    drawRect(PARCHMENT)
    drawRect(
        Brush.radialGradient(
            listOf(PARCHMENT_LIGHT.copy(alpha = 0.6f), Color.Transparent, PARCHMENT_EDGE.copy(alpha = 0.55f)),
            center = Offset(size.width / 2, size.height / 2),
            radius = maxOf(size.width, size.height) * 0.75f,
        ),
    )
}

/** The edge of the screen browned again on top of everything, as a map's edges are. */
private fun DrawScope.vignette() {
    drawRect(
        Brush.radialGradient(
            listOf(Color.Transparent, Color.Transparent, PARCHMENT_EDGE.copy(alpha = 0.45f)),
            center = Offset(size.width / 2, size.height / 2),
            radius = maxOf(size.width, size.height) * 0.72f,
        ),
    )
}

/** A coast as old maps draw it: an ink line with a couple of fading ripple lines out to sea. */
private fun DrawScope.ripples(shape: Path) {
    drawPath(shape, INK.copy(alpha = 0.10f), style = Stroke(16.dp.toPx()))
    drawPath(shape, SEA, style = Stroke(13.dp.toPx()))
    drawPath(shape, INK.copy(alpha = 0.16f), style = Stroke(8.dp.toPx()))
    drawPath(shape, SEA, style = Stroke(5.5.dp.toPx()))
}

/** The river's centre line rounded with Catmull-Rom curves, several points per authored one, widths blended. */
private fun smoothRiver(path: List<Triple<Float, Float, Float>>): List<Triple<Float, Float, Float>> {
    if (path.size < 3) return path
    fun get(i: Int) = path[i.coerceIn(0, path.lastIndex)]
    val out = mutableListOf<Triple<Float, Float, Float>>()
    for (i in 0 until path.lastIndex) {
        val a = get(i - 1); val b = get(i); val c = get(i + 1); val d = get(i + 2)
        for (k in 0 until 6) {
            val t = k / 6f
            val t2 = t * t
            val t3 = t2 * t
            fun cr(p0: Float, p1: Float, p2: Float, p3: Float) = 0.5f * (2 * p1 + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (-p0 + 3 * p1 - 3 * p2 + p3) * t3)
            out += Triple(cr(a.first, b.first, c.first, d.first), cr(a.second, b.second, c.second, d.second), b.third + (c.third - b.third) * t)
        }
    }
    out += path.last()
    return out
}

private fun DrawScope.river(river: com.sovereignedge.shepherdspath.data.River, camera: MapCamera, scale: Float) {
    val points = smoothRiver(river.path)
    for (pass in 0..1) for (i in 0 until points.lastIndex) {
        val (ax, ay, aw) = points[i]
        val (bx, by, bw) = points[i + 1]
        val width = ((aw + bw) / 2f * scale).coerceAtLeast(2.dp.toPx())
        val from = camera.at(ax to ay)
        val to = camera.at(bx to by)
        if (pass == 0) drawLine(INK.copy(alpha = 0.75f), from, to, width + 2.dp.toPx(), StrokeCap.Round)
        else drawLine(SEA, from, to, width, StrokeCap.Round)
    }
}

/**
 * Paints one region's own map: parchment, then sea or valleys, water, relief drawn as peaks, woods as trees, marsh
 * as tufts, towns in red, roads in dashed ink, and the names of seas, rivers and districts.
 */
internal fun DrawScope.drawRegionMap(atlas: Atlas, camera: MapCamera, labels: (String, Offset, Boolean) -> Unit) {
    val at = camera::at
    fun closed(shape: Outline) = smooth(shape, true, at)
    fun line(shape: Outline) = smooth(shape, false, at)
    val scale = mapRect(size, atlas.aspect, cover = true).width * camera.zoom
    val unit = 1.dp.toPx()

    parchment()
    val frame = listOf(0f to 0f, 1f to 0f, 1f to 1f, 0f to 1f)
    when (atlas.base) {
        Atlas.Base.SEA -> drawRect(SEA)
        Atlas.Base.MOUNTAIN -> {
            drawRect(HIGHLAND)
            scatter(frame, camera, 18 * unit, 1) { peak(it, 6 * unit) }
        }
        Atlas.Base.LAND -> Unit
    }
    atlas.lowland.forEach { shape ->
        drawPath(closed(shape), PARCHMENT)
        drawPath(closed(shape), INK.copy(alpha = 0.35f), style = Stroke(1.2f * unit))
    }
    // Water first with ripples cut inside it, so the land edge reads as a drawn coast.
    atlas.water.forEach { shape ->
        val path = closed(shape)
        drawPath(path, SEA)
        clipPath(path) {
            drawPath(path, INK.copy(alpha = 0.16f), style = Stroke(10 * unit))
            drawPath(path, SEA, style = Stroke(6 * unit))
            drawPath(path, SEA_DEEP.copy(alpha = 0.35f), style = Stroke(2 * unit))
        }
        drawPath(path, INK.copy(alpha = 0.8f), style = Stroke(1.3f * unit))
    }
    atlas.rivers.forEach { river(it, camera, scale) }
    atlas.land.forEach { shape -> ripples(closed(shape)) }
    atlas.land.forEach { shape ->
        drawPath(closed(shape), PARCHMENT)
        drawPath(closed(shape), INK.copy(alpha = 0.85f), style = Stroke(1.3f * unit))
    }
    atlas.highlands.forEach { shape ->
        drawPath(closed(shape), HIGHLAND.copy(alpha = 0.55f))
        scatter(shape, camera, 16 * unit, 2) { peak(it, 5.5f * unit) }
    }
    atlas.forest.forEach { shape -> scatter(shape, camera, 13 * unit, 3) { tree(it, 3.2f * unit) } }
    atlas.marsh.forEach { shape -> scatter(shape, camera, 20 * unit, 4) { tuft(it, 4 * unit) } }
    atlas.roads.forEach { drawPath(line(it), INK.copy(alpha = 0.5f), style = Stroke(1.3f * unit, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7 * unit, 4 * unit)))) }
    atlas.bridges.forEach { drawPath(line(it), INK, style = Stroke(2.2f * unit, cap = StrokeCap.Butt)) }
    // Towns as a huddle of red roofs; a town drawn smaller than a few roofs still shows one.
    atlas.urban.forEach { shape ->
        drawPath(closed(shape), ROOFS.copy(alpha = 0.18f))
        var drawn = 0
        scatter(shape, camera, 10 * unit, 6) { roof(it, 2.6f * unit); drawn++ }
        if (drawn == 0) roof(camera.at(shape.first()), 3f * unit)
    }
    atlas.labels.forEach { labels(it.text, at(it.at), it.water) }
    vignette()
}

// ---------- The world map: painted terrain, as the game's world map screen shows the Continent ----------

private val W_SEA = Color(0xFF0E2A2D)
private val W_SEA_LIGHT = Color(0xFF24605E)
private val W_LAND = Color(0xFF3B2A25)
private val W_COAST = Color(0xFF050304)
private val W_HILL = Color(0xFFA7A095)
private val W_HILL_LIGHT = Color(0xFFDAD4C8)
private val W_HILL_DARK = Color(0xFF4F483F)
private val W_RIVER = Color(0xFF24605E)
private val W_ROAD = Color(0xFFF2E6CF)

/** A hill as the painted map shows it: a lit western slope and a shadowed eastern one. */
private fun DrawScope.paintedPeak(at: Offset, size: Float) {
    val top = at + Offset(0f, -size * 0.8f)
    val left = at + Offset(-size, size * 0.5f)
    val right = at + Offset(size * 1.1f, size * 0.5f)
    drawPath(Path().apply { moveTo(top.x, top.y); lineTo(right.x, right.y); lineTo(at.x + size * 0.2f, right.y); close() }, W_HILL_DARK.copy(alpha = 0.45f))
    drawLine(W_HILL_LIGHT.copy(alpha = 0.8f), left, top, 1.2.dp.toPx(), StrokeCap.Round)
    drawLine(W_HILL_DARK.copy(alpha = 0.7f), top, right, 1.dp.toPx(), StrokeCap.Round)
}

/** An old compass rose, faint on the sea. */
private fun DrawScope.compassRose(centre: Offset, radius: Float) {
    val ink = Color(0xFFD9E0DA)
    drawCircle(ink.copy(alpha = 0.28f), radius, centre, style = Stroke(1.dp.toPx()))
    drawCircle(ink.copy(alpha = 0.22f), radius * 0.78f, centre, style = Stroke(0.8.dp.toPx()))
    for (i in 0 until 32) {
        val angle = i * Math.PI / 16
        val end = centre + Offset((kotlin.math.cos(angle) * radius * 2.6f).toFloat(), (kotlin.math.sin(angle) * radius * 2.6f).toFloat())
        drawLine(ink.copy(alpha = if (i % 4 == 0) 0.2f else 0.09f), centre, end, 0.7.dp.toPx())
    }
    for (i in 0 until 4) {
        val angle = i * Math.PI / 2 - Math.PI / 2
        val tip = centre + Offset((kotlin.math.cos(angle) * radius).toFloat(), (kotlin.math.sin(angle) * radius).toFloat())
        val side = Offset((kotlin.math.cos(angle + Math.PI / 2) * radius * 0.16f).toFloat(), (kotlin.math.sin(angle + Math.PI / 2) * radius * 0.16f).toFloat())
        drawPath(Path().apply { moveTo(tip.x, tip.y); lineTo(centre.x + side.x, centre.y + side.y); lineTo(centre.x - side.x, centre.y - side.y); close() }, ink.copy(alpha = 0.35f))
    }
}

/**
 * Paints the world map as a painted terrain map in the manner of the game's world map screen: a grey-green sea with a
 * compass rose, red-brown land with green lowlands and pale shaded mountains, rivers and faint roads, inside a dark
 * frame that fades the edges to black. The drawing is the app's own, made by hand from the layout of the world.
 */
internal fun DrawScope.drawWorld(atlas: Atlas, camera: MapCamera, sea: androidx.compose.ui.graphics.ImageBitmap? = null, labels: (String, Offset, Boolean) -> Unit) {
    val at = camera::at
    fun closed(shape: Outline) = smooth(shape, true, at)
    fun line(shape: Outline) = smooth(shape, false, at)
    val unit = 1.dp.toPx()
    val topLeft = at(0f to 0f)
    val bottomRight = at(1f to 1f)
    val frame = Rect(topLeft, bottomRight)

    drawRect(Color(0xFF0B0A09))
    clipRect(frame.left, frame.top, frame.right, frame.bottom) {
        drawRect(W_SEA, frame.topLeft, frame.size)
        // The painted sea, tiled.
        if (sea != null) drawRect(
            androidx.compose.ui.graphics.ShaderBrush(androidx.compose.ui.graphics.ImageShader(sea, androidx.compose.ui.graphics.TileMode.Repeated, androidx.compose.ui.graphics.TileMode.Repeated)),
            frame.topLeft, frame.size,
        )
        drawRect(Brush.radialGradient(listOf(W_SEA_LIGHT.copy(alpha = 0.35f), Color.Transparent), center = frame.center, radius = frame.width * 0.6f), frame.topLeft, frame.size)
        atlas.compass?.let { (x, y, r) -> compassRose(at(x to y), r * frame.width) }
        // Shallows: a pale halo around every coast.
        atlas.land.forEach { drawPath(closed(it), W_SEA_LIGHT.copy(alpha = 0.55f), style = Stroke(14 * unit)) }
        atlas.land.forEach { drawPath(closed(it), W_SEA_LIGHT.copy(alpha = 0.5f), style = Stroke(6 * unit)) }
        // A hard ink drop shadow, as if each land were a cut-out card lying on the water.
        atlas.land.forEach { shape -> drawPath(smooth(shape, true) { p -> at(p) + Offset(2.5f * unit, 4f * unit) }, Color(0xCC000000)) }
        atlas.land.forEach { shape -> drawPath(closed(shape), W_LAND) }
        // Mottling, so the land reads as painted rather than flat: soft darker and lighter patches.
        atlas.land.take(1).forEach { shape ->
            var n = 0
            scatter(shape, camera, 22 * unit, 9) {
                val light = (n++ % 3 == 0)
                drawCircle(
                    Brush.radialGradient(listOf((if (light) Color(0xFFB07A52) else Color(0xFF3E2414)).copy(alpha = 0.22f), Color.Transparent), center = it, radius = 16 * unit),
                    16 * unit, it,
                )
            }
        }
        atlas.fills.forEach { (argb, shape) ->
            drawPath(closed(shape), Color(argb).copy(alpha = 0.72f))
            drawPath(closed(shape), Color(argb).copy(alpha = 0.35f), style = Stroke(8 * unit))
        }
        // Thick ink outlines over the coloured lands, like the game's hand-drawn line work.
        atlas.land.forEach { shape -> drawPath(closed(shape), W_COAST, style = Stroke(3.2f * unit)) }
        atlas.highlands.forEach { shape ->
            drawPath(closed(shape), W_HILL.copy(alpha = 0.85f))
            scatter(shape, camera, 12 * unit, 7) { paintedPeak(it, 4.5f * unit) }
        }
        atlas.water.forEach { drawPath(closed(it), W_SEA); drawPath(closed(it), W_COAST, style = Stroke(1f * unit)) }
        atlas.rivers.forEach { river ->
            val points = smoothRiver(river.path)
            for (i in 0 until points.lastIndex) {
                val (ax, ay, aw) = points[i]
                val (bx, by, _) = points[i + 1]
                drawLine(W_RIVER, at(ax to ay), at(bx to by), (aw * frame.width).coerceAtLeast(1.6f * unit), StrokeCap.Round)
            }
        }
        atlas.roads.forEach { drawPath(line(it), W_ROAD.copy(alpha = 0.5f), style = Stroke(1f * unit, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5 * unit, 3 * unit)))) }
        atlas.labels.forEach { labels(it.text, at(it.at), it.water) }
        // The game's map fades into darkness at its edges.
        drawRect(
            Brush.radialGradient(
                listOf(Color.Transparent, Color.Transparent, Color(0xE6000000)),
                center = frame.center,
                radius = maxOf(frame.width, frame.height) * 0.62f,
            ),
            frame.topLeft, frame.size,
        )
    }
}

/** One land's mark on the world map: a round sigil with a simple charge of the app's own design, rimmed in red. */
internal fun DrawScope.drawShield(region: String, centre: Offset, size: Float, dim: Boolean = false) {
    val r = size * 0.6f
    val (field, charge) = when (region) {
        "Cult" -> Color(0xFF1A0E12) to Color(0xFFE8293A)
        "Darkwood" -> Color(0xFF2B4A26) to Color(0xFFF2E6CF)
        "Anura" -> Color(0xFF6B8A3A) to Color(0xFFFFF1D6)
        "Anchordeep" -> Color(0xFF1F5A5C) to Color(0xFFF2E6CF)
        "Silk Cradle" -> Color(0xFF6A2E5E) to Color(0xFFF7D9EC)
        "Woolhaven" -> Color(0xFFD9E0E6) to Color(0xFF2A3440)
        else -> Color(0xFF1C1418) to Color(0xFFE8DCC4)
    }
    // A scarlet glow, then eight thorns of ink around the disc, then the disc itself.
    drawCircle(Brush.radialGradient(listOf(Color(0x88E8293A), Color.Transparent), center = centre, radius = r * 1.9f), r * 1.9f, centre)
    val thorns = Path()
    for (i in 0 until 8) {
        val a = i * Math.PI / 4 - Math.PI / 2
        val half = Math.PI / 14
        val tip = r * (if (i % 2 == 0) 1.45f else 1.25f)
        thorns.moveTo(centre.x + (kotlin.math.cos(a - half) * r * 0.9f).toFloat(), centre.y + (kotlin.math.sin(a - half) * r * 0.9f).toFloat())
        thorns.lineTo(centre.x + (kotlin.math.cos(a) * tip).toFloat(), centre.y + (kotlin.math.sin(a) * tip).toFloat())
        thorns.lineTo(centre.x + (kotlin.math.cos(a + half) * r * 0.9f).toFloat(), centre.y + (kotlin.math.sin(a + half) * r * 0.9f).toFloat())
        thorns.close()
    }
    drawPath(thorns, Color(0xFF050304))
    drawCircle(Color(0xFF050304), r * 1.08f, centre + Offset(0f, 2.dp.toPx()))
    drawCircle(field, r, centre)
    val cx = centre.x
    val cy = centre.y
    val s = r * 0.55f
    val stroke = 1.6.dp.toPx()
    when (region) {
        "Cult" -> {
            // A three-pointed crown.
            drawPath(Path().apply {
                moveTo(cx - s, cy + s * 0.55f); lineTo(cx - s, cy - s * 0.35f); lineTo(cx - s * 0.5f, cy + s * 0.05f)
                lineTo(cx, cy - s * 0.8f); lineTo(cx + s * 0.5f, cy + s * 0.05f); lineTo(cx + s, cy - s * 0.35f); lineTo(cx + s, cy + s * 0.55f); close()
            }, charge)
        }
        "Darkwood" -> {
            // A pine.
            drawPath(Path().apply { moveTo(cx, cy - s); lineTo(cx + s * 0.75f, cy + s * 0.55f); lineTo(cx - s * 0.75f, cy + s * 0.55f); close() }, charge)
            drawLine(charge, Offset(cx, cy + s * 0.5f), Offset(cx, cy + s * 0.95f), stroke * 1.4f)
        }
        "Anura" -> {
            // A mushroom.
            drawArc(charge, 180f, 180f, true, Offset(cx - s, cy - s * 0.8f), Size(s * 2f, s * 1.5f))
            drawRect(charge, Offset(cx - s * 0.25f, cy - s * 0.05f), Size(s * 0.5f, s * 0.9f))
            drawCircle(field, s * 0.16f, Offset(cx - s * 0.4f, cy - s * 0.4f))
            drawCircle(field, s * 0.13f, Offset(cx + s * 0.35f, cy - s * 0.5f))
        }
        "Anchordeep" -> {
            // Three waves.
            for (row in -1..1) {
                val y = cy + row * s * 0.55f
                drawPath(Path().apply {
                    moveTo(cx - s, y)
                    quadraticTo(cx - s * 0.5f, y - s * 0.35f, cx, y)
                    quadraticTo(cx + s * 0.5f, y + s * 0.35f, cx + s, y)
                }, charge, style = Stroke(stroke))
            }
        }
        "Silk Cradle" -> {
            // A web: spokes and two rings.
            for (i in 0 until 8) {
                val a = i * Math.PI / 4
                drawLine(charge, Offset(cx, cy), Offset(cx + (kotlin.math.cos(a) * s).toFloat(), cy + (kotlin.math.sin(a) * s).toFloat()), stroke * 0.7f)
            }
            drawCircle(charge, s * 0.45f, Offset(cx, cy), style = Stroke(stroke * 0.7f))
            drawCircle(charge, s * 0.85f, Offset(cx, cy), style = Stroke(stroke * 0.7f))
        }
        "Woolhaven" -> {
            // A snowflake.
            for (i in 0 until 3) {
                val a = i * Math.PI / 3
                val dx = (kotlin.math.cos(a) * s).toFloat()
                val dy = (kotlin.math.sin(a) * s).toFloat()
                drawLine(charge, Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy), stroke)
            }
            drawCircle(charge, s * 0.2f, Offset(cx, cy))
        }
        else -> drawCircle(charge, s * 0.4f, Offset(cx, cy))
    }
    drawCircle(Color(0xFFE8293A), r * 0.9f, centre, style = Stroke(1.4.dp.toPx()))
    drawCircle(Color(0xFF050304), r, centre, style = Stroke(2.2.dp.toPx()))
    if (dim) drawCircle(Color(0x88000000), r, centre)
}
