package com.sovereignedge.shepherdspath.ui.home

import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sovereignedge.shepherdspath.GuideApp
import com.sovereignedge.shepherdspath.R
import com.sovereignedge.shepherdspath.data.Companion
import com.sovereignedge.shepherdspath.data.Entry
import com.sovereignedge.shepherdspath.data.Kind
import com.sovereignedge.shepherdspath.data.Place
import com.sovereignedge.shepherdspath.data.Places
import com.sovereignedge.shepherdspath.data.Region
import com.sovereignedge.shepherdspath.data.Regions
import com.sovereignedge.shepherdspath.data.Setup
import com.sovereignedge.shepherdspath.ui.LocalNeedPlaythrough
import com.sovereignedge.shepherdspath.ui.common.AppIcon
import com.sovereignedge.shepherdspath.ui.common.AppIconButton
import com.sovereignedge.shepherdspath.ui.common.SpoilerRow
import com.sovereignedge.shepherdspath.ui.common.Spoilers
import com.sovereignedge.shepherdspath.ui.common.rememberStoryAhead
import com.sovereignedge.shepherdspath.ui.entries.kindIcon
import com.sovereignedge.shepherdspath.ui.map.importMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.hypot
import kotlin.math.roundToInt

private val REGION_COLORS = listOf(
    Color(0xFF8E6BFF), Color(0xFF4FB8E3), Color(0xFFFFA63D), Color(0xFF3FCF9A), Color(0xFFFF4F9A), Color(0xFFFFD166),
)

/** Everything pinned to one spot. [place] is null for a region's catch-all pin. */
private data class Pin(val region: Region, val place: Place?, val at: Pair<Float, Float>, val entries: List<Entry>) {
    val key: String get() = place?.name ?: "region:${region.name}"
}

/** What a pin's sheet lists. */
private data class PinSheet(val key: String, val title: String, val blurb: String, val entries: List<Entry>)

/** The sheet key for entries tied to no one region: statewide sets, or places the map can't position. */
private const val ACROSS_KEY = "across"

/** Where the whole map's "Across the Continent" marker sits: out in the open sea west of the mainland. */
private val ACROSS_AT = 0.14f to 0.86f

/**
 * The home screen: the map, edge to edge. Tapping a region flies the map into it and pins everything the guide knows
 * there (story steps, side quests, collections) to the towns and landmarks its text names.
 * With the player's own map picture imported, that picture is shown instead and regions are labels on it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    app: GuideApp,
    modifier: Modifier,
    onOpenList: (Kind, String) -> Unit,
    onOpenEntry: (Long) -> Unit,
    onOpenPins: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNow: () -> Unit,
    onNewPlaythrough: () -> Unit,
    onOpenAi: () -> Unit,
) {
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val playthrough = settings.activePlaythrough
    val playthroughs by remember { app.repo.playthroughs() }.collectAsStateWithLifecycle(emptyList())
    val active = playthroughs.firstOrNull { it.id == playthrough }
    val placed by remember(playthrough) { app.repo.placed(playthrough) }.collectAsStateWithLifecycle(emptyList())
    val needPlaythrough = LocalNeedPlaythrough.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // The same picture the pins map uses. With one imported, it becomes the home map and the regions sit on it as labels.
    val image by produceState<ImageBitmap?>(null, settings.mapVersion) {
        value = withContext(Dispatchers.IO) { app.mapFile.takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path)?.asImageBitmap() } }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            if (withContext(Dispatchers.IO) { importMap(context, uri, app.mapFile) }) app.settings.bumpMapVersion()
            else app.generator.message.value = "That picture couldn't be read."
        }
    }

    var openName by rememberSaveable { mutableStateOf<String?>(null) }
    val open = Regions.all.firstOrNull { it.name == openName }
    var hidden by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var pinSheet by remember { mutableStateOf<String?>(null) }
    var topicsFor by remember { mutableStateOf<Region?>(null) }
    BackHandler(enabled = open != null) { openName = null }

    // What is pinned where, across the whole map: an entry goes to the place its text names, or failing that to its
    // region's catch-all pin. The map shows one region's pins when it is open, and all of them once pinched in.
    val located = remember(placed) {
        placed.map { entry ->
            val place = Places.locate(entry)
            // Places out at sea belong to no land; their pins go with the nearest land's, at the place itself.
            val region = Regions.all.firstOrNull { it.name == (place?.region?.takeIf { r -> r.isNotEmpty() } ?: entry.region) }
                ?: place?.let { p -> Regions.all.minByOrNull { kotlin.math.hypot(it.home.first - p.x, it.home.second - p.y) } }
            Triple(region, place, entry)
        }
    }
    // Entries tied to no region (statewide sets, unplaced spots) would otherwise never reach the map.
    val acrossWorld = remember(located) { located.filter { it.first == null }.map { it.third } }
    val pins = remember(located, hidden) {
        located.filter { it.third.kind.name !in hidden }
            .mapNotNull { (region, place, entry) -> region?.let { Triple(it, place, entry) } }
            .groupBy({ it.first to it.second }, { it.third })
            // The catch-all pin sits at the region's home spot on its own map.
            .map { (where, entries) ->
                val (region, place) = where
                Pin(region, place, place?.let { it.x to it.y } ?: region.home, entries)
            }
    }
    // Only the groups that have something in the open region get a filter chip.
    val kindsHere = remember(open, placed) {
        val region = open ?: return@remember emptyList<Kind>()
        val here = placed.filter { entry -> (Places.locate(entry)?.region ?: entry.region) == region.name }.map { it.kind }.toSet()
        Kind.REGIONAL.filter { it in here }
    }
    val standing = remember(placed, active) { Companion.standing(placed, active?.setup ?: Setup()) }
    val picture = image

    Box(modifier.fillMaxSize()) {
        if (picture != null) {
            PictureMap(placed, picture, settings.regionAnchors, Modifier.fillMaxSize(), onPick = { topicsFor = it }) { region, x, y ->
                app.settings.setRegionAnchor(region.name, x, y)
            }
        } else {
            DrawnMap(placed, open, pins, acrossWorld, Modifier.fillMaxSize(), onOpenRegion = { openName = it?.name }, onOpenPin = { pinSheet = it.key }, onOpenAcross = { pinSheet = ACROSS_KEY })
        }

        // ---------- Top: where you are, or the open region ----------
        Row(Modifier.statusBarsPadding().fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.weight(1f, fill = false)) {
                if (open != null) {
                    Row(Modifier.padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        AppIconButton(R.drawable.ic_arrow_back, "Back to the whole map") { openName = null }
                        Column {
                            Text(open.name.uppercase(), style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(open.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                } else {
                    val next = standing.next
                    Column(Modifier.clickable { if (active == null) onNewPlaythrough() else onOpenNow() }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        if (active == null) androidx.compose.foundation.Image(
                            androidx.compose.ui.res.painterResource(R.drawable.wordmark),
                            contentDescription = "Shepherd's Path",
                            modifier = Modifier.height(30.dp),
                        ) else Text(
                            active.name.uppercase(),
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            when {
                                active == null -> "Tap to start a playthrough"
                                next != null -> "Next: ${next.title}"
                                else -> "Story complete"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Row {
                    AppIconButton(R.drawable.ic_image, "Use my own map picture") { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    AppIconButton(R.drawable.ic_pin, "My pins", onClick = onOpenPins)
                    AppIconButton(R.drawable.ic_settings, "Settings", onClick = onOpenSettings)
                }
            }
        }

        // ---------- Bottom: what to show in the open region, and the AI button ----------
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 10.dp)) {
            ExtendedFloatingActionButton(
                onClick = onOpenAi,
                icon = { AppIcon(R.drawable.ic_sparkle, null, Modifier.size(20.dp)) },
                text = { Text("AI") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.align(Alignment.End).padding(end = 16.dp, bottom = 8.dp),
            )
            if (open != null) {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    kindsHere.forEach { kind ->
                        val on = kind.name !in hidden
                        FilterChip(
                            selected = on,
                            onClick = { hidden = if (on) hidden + kind.name else hidden - kind.name },
                            label = { Text(kind.label) },
                            leadingIcon = { AppIcon(kindIcon(kind), null, Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                selectedContainerColor = kindColor(kind),
                                selectedLabelColor = INK,
                                selectedLeadingIconColor = INK,
                            ),
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = { topicsFor = open },
                        label = { Text("Lists") },
                        colors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
                    )
                }
            } else if (picture == null) {
                Text(
                    "Tap a sigil to open its land",
                    style = MaterialTheme.typography.labelMedium.copy(shadow = Shadow(Color(0xCC0B1E2A), Offset(0f, 1f), 6f)),
                    color = Color.White,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }

    // ---------- Sheets ----------
    val ahead = rememberStoryAhead(app)
    val shownPin = pins.firstOrNull { it.key == pinSheet }
    val sheet = when {
        shownPin != null -> PinSheet(
            shownPin.key,
            shownPin.place?.name ?: "Around ${shownPin.region.name}",
            if (shownPin.place != null) "The pin marks the area, not the exact spot. Each page says where to look."
            else "These are somewhere in ${shownPin.region.name}, at a place the map can't position yet. Each page says where to look.",
            shownPin.entries,
        )
        pinSheet == ACROSS_KEY && acrossWorld.isNotEmpty() -> PinSheet(
            ACROSS_KEY, "Across the Continent",
            "These are spread across the state, or at places the map can't position yet. Each page says where to look.",
            acrossWorld,
        )
        else -> null
    }
    if (sheet != null) {
        ModalBottomSheet(onDismissRequest = { pinSheet = null }) {
            Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) {
                Text(sheet.title.uppercase(), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(horizontal = 24.dp))
                Text(
                    sheet.blurb,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                Spacer(Modifier.height(8.dp))
                // A pin can hold several types; with more than one, chips narrow the list to one of them.
                var only by remember(sheet.key) { mutableStateOf<Kind?>(null) }
                val kindsInPin = Kind.REGIONAL.filter { k -> sheet.entries.any { it.kind == k } }
                if (kindsInPin.size > 1) {
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = only == null, onClick = { only = null }, label = { Text("All ${sheet.entries.size}") })
                        kindsInPin.forEach { kind ->
                            FilterChip(
                                selected = only == kind,
                                onClick = { only = if (only == kind) null else kind },
                                label = { Text("${kind.label} ${sheet.entries.count { it.kind == kind }}") },
                                leadingIcon = { AppIcon(kindIcon(kind), null, Modifier.size(16.dp)) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = kindColor(kind), selectedLabelColor = INK, selectedLeadingIconColor = INK),
                            )
                        }
                    }
                }
                sheet.entries.filter { only == null || it.kind == only }.sortedBy { Kind.REGIONAL.indexOf(it.kind) }.forEach { entry ->
                    if (ahead(entry)) {
                        SpoilerRow { Spoilers.reveal(entry.id) }
                        return@forEach
                    }
                    Row(
                        Modifier.fillMaxWidth().clickable { pinSheet = null; onOpenEntry(entry.id) }.padding(start = 12.dp, end = 20.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = entry.done, onCheckedChange = { done ->
                            if (playthrough == 0L) needPlaythrough() else scope.launch { app.repo.setEntryDone(playthrough, entry.id, done) }
                        })
                        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                            Text(entry.kind.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = kindColor(entry.kind))
                            Text(entry.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (entry.summary.isNotBlank()) {
                                Text(entry.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }

    topicsFor?.let { region ->
        ModalBottomSheet(onDismissRequest = { topicsFor = null }) {
            Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) {
                Text(region.name.uppercase(), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(horizontal = 24.dp))
                Text(region.tagline, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 24.dp))
                Spacer(Modifier.height(12.dp))
                Kind.REGIONAL.forEach { kind ->
                    val rows = placed.filter { it.kind == kind && it.region == region.name }
                    // The story is always offered; a map group only when it has something in this region.
                    if (rows.isEmpty() && kind != Kind.MISSION) return@forEach
                    Row(
                        Modifier.fillMaxWidth().clickable { topicsFor = null; onOpenList(kind, region.name) }.padding(horizontal = 24.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(kindIcon(kind), null, Modifier.size(24.dp))
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(kind.label, style = MaterialTheme.typography.titleMedium)
                            Text(kind.blurb, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(if (rows.isEmpty()) "—" else "${rows.count { it.done }}/${rows.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AppIcon(R.drawable.ic_chevron, null, Modifier.padding(start = 8.dp).size(20.dp))
                    }
                }
                if (picture != null) {
                    TextButton(onClick = { topicsFor = null; app.mapFile.delete(); app.settings.bumpMapVersion() }, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text("Go back to the drawn map")
                    }
                }
            }
        }
    }
}

/**
 * The drawn maps with their camera. With no region open it shows the world map with a name and a count on each
 * region; opening one shows that region's own map (every land shares the world map), names its places
 * and pins what is there. Both can be pinched and dragged.
 */
@Composable
private fun DrawnMap(
    placed: List<Entry>,
    open: Region?,
    pins: List<Pin>,
    across: List<Entry>,
    modifier: Modifier,
    onOpenRegion: (Region?) -> Unit,
    onOpenPin: (Pin) -> Unit,
    onOpenAcross: () -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val scope = rememberCoroutineScope()
    // The land sigils and the sea are painted art (made in Gemini for this app, see content/ART_PROMPTS.md).
    val sigils = mapOf(
        "Cult" to ImageBitmap.imageResource(R.drawable.sigil_cult),
        "Darkwood" to ImageBitmap.imageResource(R.drawable.sigil_darkwood),
        "Anura" to ImageBitmap.imageResource(R.drawable.sigil_anura),
        "Anchordeep" to ImageBitmap.imageResource(R.drawable.sigil_anchordeep),
        "Silk Cradle" to ImageBitmap.imageResource(R.drawable.sigil_silk_cradle),
        "Woolhaven" to ImageBitmap.imageResource(R.drawable.sigil_woolhaven),
    )
    val seaTile = ImageBitmap.imageResource(R.drawable.sea_tile)
    val halo = Shadow(PARCHMENT, Offset(0f, 0f), 8f)
    val regionLabel = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp, color = INK, shadow = halo, letterSpacing = 1.sp)
    val countLabel = MaterialTheme.typography.labelMedium.copy(color = INK, shadow = halo)
    val countyLabel = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 2.sp, color = INK.copy(alpha = 0.6f), shadow = halo)
    val waterLabel = MaterialTheme.typography.labelMedium.copy(fontStyle = FontStyle.Italic, letterSpacing = 1.5.sp, color = Color(0xFF34514A), shadow = Shadow(SEA, Offset.Zero, 6f))
    val areaLabel = MaterialTheme.typography.labelMedium.copy(fontFamily = MaterialTheme.typography.titleLarge.fontFamily, letterSpacing = 2.sp, color = INK.copy(alpha = 0.75f), shadow = halo)
    val placeLabel = MaterialTheme.typography.labelMedium.copy(color = INK, shadow = halo)
    val pinCount = MaterialTheme.typography.labelLarge.copy(color = Color(0xFFE9DFC7))
    val shieldPlate = MaterialTheme.typography.labelSmall.copy(fontFamily = MaterialTheme.typography.titleLarge.fontFamily, fontSize = 11.sp, color = Color(0xFFE6DCC4))
    val worldWater = MaterialTheme.typography.labelMedium.copy(fontStyle = FontStyle.Italic, letterSpacing = 2.sp, color = Color(0xCCD3DED8))
    val worldArea = MaterialTheme.typography.labelSmall.copy(fontFamily = MaterialTheme.typography.titleLarge.fontFamily, letterSpacing = 3.sp, color = Color(0x99EADFC6))

    val atlas = open?.map
    // The camera: set when a region opens or closes, moved directly by the player's fingers.
    val zoom = remember { Animatable(1f) }
    val focusX = remember { Animatable(0.5f) }
    val focusY = remember { Animatable(0.5f) }
    var canvasSize by remember { mutableStateOf(Size.Zero) }
    LaunchedEffect(open, canvasSize) {
        if (open != null) {
            zoom.snapTo(open.zoom)
            focusX.snapTo(open.focus.first)
            focusY.snapTo(open.focus.second)
        } else if (canvasSize != Size.Zero) {
            // The world map opens framed on the regions, as large as the screen allows.
            val (z, f) = worldView(canvasSize)
            zoom.snapTo(z)
            focusX.snapTo(f.first)
            focusY.snapTo(f.second)
        }
    }
    val shown = if (open == null) emptyList() else pins.filter { it.region.atlas == open.atlas }


    // The gesture handlers are long-lived coroutines, so they read the current pins and callbacks through these.
    val pinsNow by rememberUpdatedState(shown)
    val openNow by rememberUpdatedState(open)
    val openRegion by rememberUpdatedState(onOpenRegion)
    val openPin by rememberUpdatedState(onOpenPin)
    val openAcross by rememberUpdatedState(onOpenAcross)
    val acrossNow by rememberUpdatedState(across)
    fun camera(canvas: Size) = openNow?.map.let { a ->
        MapCamera(canvas, zoom.value, focusX.value, focusY.value, a?.aspect ?: Regions.ASPECT, cover = a != null).clamped()
    }

    Canvas(
        modifier
            .onSizeChanged { canvasSize = Size(it.width.toFloat(), it.height.toFloat()) }
            // The canvas only answers taps, so TalkBack gets the same choices as actions.
            .semantics {
                contentDescription = if (open == null) "Map of the lands" else "Map of ${open.name}"
                customActions = if (open == null) {
                    Regions.all.map { region -> CustomAccessibilityAction("Open ${region.name}") { onOpenRegion(region); true } } +
                        listOfNotNull(if (across.isEmpty()) null else CustomAccessibilityAction("Open Across the lands") { onOpenAcross(); true })
                } else shown.map { pin -> CustomAccessibilityAction("Open ${pin.place?.name ?: pin.region.name}") { onOpenPin(pin); true } }
            }
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, factor, _ ->
                    val next = camera(Size(size.width.toFloat(), size.height.toFloat())).moved(centroid, pan, factor)
                    scope.launch {
                        zoom.snapTo(next.zoom)
                        focusX.snapTo(next.focusX)
                        focusY.snapTo(next.focusY)
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { tap ->
                    val camera = camera(Size(size.width.toFloat(), size.height.toFloat()))
                    if (openNow != null) {
                        // A pin under the finger opens its sheet.
                        pinsNow.zip(pinSpots(camera, pinsNow, PIN_GAP.toPx())).map { (pin, spot) -> pin to (spot - tap).let { d -> hypot(d.x, d.y) } }
                            .filter { it.second <= 30.dp.toPx() }.minByOrNull { it.second }?.first?.let { openPin(it) }
                        return@detectTapGestures
                    }
                    val nearAcross = acrossNow.isNotEmpty() && (camera.at(ACROSS_AT) - tap).let { d -> hypot(d.x, d.y) } <= 30.dp.toPx()
                    if (nearAcross) {
                        openAcross()
                    } else {
                        val (x, y) = camera.toMap(tap)
                        Regions.at(x, y)?.let { openRegion(it) }
                    }
                }
            },
    ) {
        val camera = MapCamera(size, zoom.value, focusX.value, focusY.value, atlas?.aspect ?: Regions.ASPECT, cover = atlas != null).clamped()

        // Space already taken by a pin or a name, so later names can keep clear of it.
        val taken = mutableListOf<Rect>()

        /**
         * Writes [text] centred on [centre], [below] it when given. With [above] as well, a name that would land on
         * something already drawn tries that spot instead, and is left out if both are taken.
         */
        fun label(text: String, style: TextStyle, centre: Offset, below: Float = 0f, above: Float? = null) {
            val measured = measurer.measure(text, style)
            // Off-screen names are skipped rather than squeezed against the edge.
            if (centre.x < -40f || centre.x > size.width + 40f || centre.y < -40f || centre.y > size.height + 40f) return
            val left = (centre.x - measured.size.width / 2f).coerceIn(4.dp.toPx(), (size.width - measured.size.width - 4.dp.toPx()).coerceAtLeast(4.dp.toPx()))
            val tops = listOfNotNull(centre.y + below - if (below == 0f) measured.size.height / 2f else 0f, above?.let { centre.y - it - measured.size.height })
            val box = { top: Float -> Rect(Offset(left, top), Size(measured.size.width.toFloat(), measured.size.height.toFloat())) }
            val top = if (above == null) tops.first() else tops.firstOrNull { t -> taken.none { it.overlaps(box(t)) } } ?: return
            taken += box(top)
            drawText(measured, topLeft = Offset(left, top))
        }

        if (atlas == null) {
            drawWorld(Regions.world, camera, seaTile) { text, at, water -> label(if (water) text else text.uppercase(), if (water) worldWater else worldArea, at) }
            val shieldSize = 24.dp.toPx()
            /**
             * A name on a dark plate beside a shield, as the game's world map labels its regions. [side] is where it goes:
             * below the shield, or to its left for the coastal regions that sit close together.
             */
            fun plate(text: String, shield: Offset, style: TextStyle, left: Boolean = false) {
                val measured = measurer.measure(text, style)
                val pad = Offset(6.dp.toPx(), 2.dp.toPx())
                val box = Size(measured.size.width + pad.x * 2, measured.size.height + pad.y * 2)
                val wanted = if (left) Offset(shield.x - shieldSize * 0.62f - box.width, shield.y - box.height / 2f)
                else Offset(shield.x - box.width / 2f, shield.y + shieldSize * 0.7f)
                // Kept on screen: a plate at the edge slides in rather than being cut off.
                val topLeft = Offset(wanted.x.coerceIn(2.dp.toPx(), size.width - box.width - 2.dp.toPx()), wanted.y)
                // An inked pill: black outline, thin scarlet line inside.
                val pill = CornerRadius(box.height / 2f)
                drawRoundRect(Color(0xF00A0609), topLeft, box, pill)
                drawRoundRect(Color(0xFF050304), topLeft, box, pill, style = Stroke(2.dp.toPx()))
                drawRoundRect(Color(0xFF5A1C26), topLeft + Offset(2.dp.toPx(), 2.dp.toPx()), Size(box.width - 4.dp.toPx(), box.height - 4.dp.toPx()), CornerRadius(box.height / 2f - 2.dp.toPx()), style = Stroke(1.dp.toPx()))
                drawText(measured, topLeft = topLeft + pad)
                taken += Rect(topLeft, box)
            }
            Regions.VIZIMA?.let { spot ->
                val centre = camera.at(spot)
                drawShield("Vizima", centre, shieldSize * 0.8f, dim = true)
                plate("Vizima", centre, shieldPlate.copy(color = shieldPlate.color.copy(alpha = 0.6f)), left = true)
            }
            Regions.all.forEach { region ->
                val rows = placed.filter { it.region == region.name }
                val centre = camera.at(region.label)
                val art = sigils[region.name]
                if (art == null) drawShield(region.name, centre, shieldSize)
                else {
                    val side = (shieldSize * 1.9f).toInt()
                    drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0x88E8293A), Color.Transparent), center = centre, radius = side * 0.85f), side * 0.85f, centre)
                    drawImage(art, dstOffset = androidx.compose.ui.unit.IntOffset((centre.x - side / 2f).toInt(), (centre.y - side / 2f).toInt()), dstSize = androidx.compose.ui.unit.IntSize(side, side), filterQuality = androidx.compose.ui.graphics.FilterQuality.High)
                }
                val name = if (region.name == "Cult") "The Cult" else region.name
                plate(name + if (rows.isEmpty()) "" else "  ${rows.count { it.done }}/${rows.size}", centre, shieldPlate)
            }
            // Entries tied to no region and places the map can't position share one marker out at sea.
            if (across.isNotEmpty()) {
                val spot = camera.at(Regions.ACROSS)
                drawMarker(spot, 14.dp.toPx(), Color(0xFFC9A65A), dashed = true)
                val count = measurer.measure(across.size.toString(), pinCount)
                drawText(count, topLeft = Offset(spot.x - count.size.width / 2f, spot.y - count.size.height / 2f))
                plate("Across the lands", spot + Offset(0f, 2.dp.toPx()), shieldPlate)
            }
            return@Canvas
        }

        drawRegionMap(atlas, camera) { text, at, water -> label(if (water) text else text.uppercase(), if (water) waterLabel else areaLabel, at) }
        // Name every known place on this map, then pin what the guide has there.
        val pinned = shown.mapNotNull { it.place?.name }.toSet()
        Places.all.filter { it.atlas == atlas.id && it.name !in pinned }.forEach { place ->
            val spot = camera.at(place.x to place.y)
            drawCircle(INK, 3.dp.toPx(), spot)
            drawCircle(PARCHMENT, 1.6.dp.toPx(), spot)
            label(place.name, placeLabel.copy(color = INK.copy(alpha = 0.8f)), spot, below = 5.dp.toPx())
        }
        val spots = pinSpots(camera, shown, PIN_GAP.toPx())
        shown.zip(spots).forEach { (_, spot) -> taken += Rect(spot, 16.dp.toPx()) }
        shown.zip(spots).forEach { (pin, spot) ->
            val allDone = pin.entries.all { it.done }
            // The pin's rim takes the colour of whatever there is most of at that place.
            val colour = kindColor(pin.entries.groupingBy { it.kind }.eachCount().maxBy { it.value }.key)
            val radius = if (pin.entries.size > 9) 16.dp.toPx() else 13.dp.toPx()
            drawMarker(spot, radius, colour.copy(alpha = if (allDone) 0.4f else 1f), dashed = pin.place == null)
            val count = measurer.measure(pin.entries.size.toString(), pinCount)
            drawText(count, topLeft = Offset(spot.x - count.size.width / 2f, spot.y - count.size.height / 2f))
            label(pin.place?.name ?: "Around ${pin.region.name}", placeLabel, spot, below = radius + 7.dp.toPx(), above = radius + 7.dp.toPx())
        }
    }
}

/**
 * How the world map first appears on a canvas of [canvas]: the zoom and focus that frame every region's shield,
 * as large as fits both ways.
 */
private fun worldView(canvas: Size): Pair<Float, Pair<Float, Float>> {
    val spots = Regions.all.map { it.label } + Regions.ACROSS
    val minX = spots.minOf { it.first } - 0.07f
    val maxX = spots.maxOf { it.first } + 0.07f
    val minY = spots.minOf { it.second } - 0.06f
    val maxY = spots.maxOf { it.second } + 0.1f
    val rect = mapRect(canvas, Regions.ASPECT)
    val zoom = minOf(1f / (maxX - minX), canvas.height / (rect.height * (maxY - minY))).coerceIn(1f, MAX_ZOOM)
    val camera = MapCamera(canvas, zoom, (minX + maxX) / 2, (minY + maxY) / 2).clamped()
    return zoom to (camera.focusX to camera.focusY)
}

/**
 * A map marker in the style of the game's: a dark disc with a coloured rim. A catch-all pin, standing for a whole
 * region rather than one place, gets a dashed rim.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMarker(spot: Offset, radius: Float, rim: Color, dashed: Boolean) {
    drawCircle(Color(0x66000000), radius + 3.dp.toPx(), spot + Offset(0f, 2.dp.toPx()))
    drawCircle(Color(0xFF1C1814), radius + 2.dp.toPx(), spot)
    drawCircle(rim, radius, spot, style = Stroke(2.5.dp.toPx(), pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(6f, 5f)) else null))
}

/**
 * The player's own picture as the map: one label per region, where a tap picks the nearest label and a label can be
 * held and dragged to where that region really is on their map.
 */
@Composable
private fun PictureMap(
    placed: List<Entry>,
    image: ImageBitmap,
    saved: Map<String, Pair<Float, Float>>,
    modifier: Modifier,
    onPick: (Region) -> Unit,
    onMove: (Region, Float, Float) -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.titleLarge.copy(fontSize = MaterialTheme.typography.titleSmall.fontSize, color = INK)
    val outline = MaterialTheme.colorScheme.background
    val aspect = image.width.toFloat() / image.height
    // A label being dragged, before it is saved on release.
    var dragging by remember { mutableStateOf<Pair<Region, Offset>?>(null) }

    val pick by rememberUpdatedState(onPick)
    val move by rememberUpdatedState(onMove)
    val aspectNow by rememberUpdatedState(aspect)
    // Read through state, not through a captured function: the gesture coroutines below outlive any one composition.
    val savedNow by rememberUpdatedState(saved)
    val anchor = { region: Region -> dragging?.takeIf { it.first == region }?.second?.let { it.x to it.y } ?: savedNow[region.name] ?: region.label }
    Canvas(
        modifier
            .semantics {
                customActions = Regions.all.map { region -> CustomAccessibilityAction("Pick ${region.name}") { onPick(region); true } }
            }
            .pointerInput(Unit) {
                detectTapGestures { tap ->
                    val rect = mapRect(Size(size.width.toFloat(), size.height.toFloat()), aspectNow)
                    val x = (tap.x - rect.left) / rect.width
                    val y = (tap.y - rect.top) / rect.height
                    Regions.all.takeIf { x in 0f..1f && y in 0f..1f }?.minByOrNull { r -> anchor(r).let { hypot(it.first - x, it.second - y) } }?.let { pick(it) }
                }
            }
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { start ->
                        val rect = mapRect(Size(size.width.toFloat(), size.height.toFloat()), aspectNow)
                        val x = (start.x - rect.left) / rect.width
                        val y = (start.y - rect.top) / rect.height
                        Regions.all.minByOrNull { r -> anchor(r).let { hypot(it.first - x, it.second - y) } }
                            ?.takeIf { r -> anchor(r).let { hypot((it.first - x) * rect.width, (it.second - y) * rect.height) } < 56.dp.toPx() }
                            ?.let { dragging = it to Offset(x, y) }
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        val rect = mapRect(Size(size.width.toFloat(), size.height.toFloat()), aspectNow)
                        dragging = dragging?.let { (region, at) ->
                            region to Offset((at.x + amount.x / rect.width).coerceIn(0f, 1f), (at.y + amount.y / rect.height).coerceIn(0f, 1f))
                        }
                    },
                    onDragEnd = { dragging?.let { (region, at) -> move(region, at.x, at.y) }; dragging = null },
                    onDragCancel = { dragging = null },
                )
            },
    ) {
        val rect = mapRect(size, aspect)
        drawImage(image, dstOffset = IntOffset(rect.left.roundToInt(), rect.top.roundToInt()), dstSize = IntSize(rect.width.roundToInt(), rect.height.roundToInt()))
        Regions.all.forEachIndexed { index, region ->
            val rows = placed.filter { it.region == region.name }
            val text = region.name.uppercase() + if (rows.isEmpty()) "" else "  ${rows.count { it.done }}/${rows.size}"
            val label = measurer.measure(text, labelStyle)
            val (ax, ay) = anchor(region)
            val centre = Offset(rect.left + ax * rect.width, rect.top + ay * rect.height)
            val pad = Offset(10.dp.toPx(), 5.dp.toPx())
            val box = Size(label.size.width + pad.x * 2, label.size.height + pad.y * 2)
            val corner = Offset(
                (centre.x - box.width / 2).coerceIn(0f, (size.width - box.width).coerceAtLeast(0f)),
                (centre.y - box.height / 2).coerceIn(0f, (size.height - box.height).coerceAtLeast(0f)),
            )
            drawRoundRect(outline, corner - Offset(2.dp.toPx(), 2.dp.toPx()), Size(box.width + 4.dp.toPx(), box.height + 4.dp.toPx()), CornerRadius(box.height))
            drawRoundRect(REGION_COLORS[index % REGION_COLORS.size].copy(alpha = if (dragging?.first == region) 0.7f else 1f), corner, box, CornerRadius(box.height))
            drawText(label, topLeft = corner + pad)
        }
    }
}

/** How far apart two pins must sit on screen to be told apart and tapped. */
private val PIN_GAP = 40.dp

/**
 * Where each pin is drawn. Pins at named places sit on the place. A region's catch-all pin sits on the region's name,
 * but steps aside when that would put it on top of another pin, so both can be read and tapped.
 */
private fun pinSpots(camera: MapCamera, pins: List<Pin>, gap: Float): List<Offset> {
    val fixed = pins.map { if (it.place != null) camera.at(it.at) else null }
    val placed = fixed.filterNotNull().toMutableList()
    val steps = listOf(Offset(0f, 1f), Offset(1f, 0f), Offset(-1f, 0f), Offset(0f, -1f), Offset(1f, 1f), Offset(-1f, 1f))
    return pins.mapIndexed { index, pin ->
        fixed[index] ?: run {
            val home = camera.at(pin.at)
            val clear = { at: Offset -> placed.none { hypot(it.x - at.x, it.y - at.y) < gap } }
            val spot = if (clear(home)) home else (1..3).asSequence().flatMap { ring -> steps.asSequence().map { home + it * (gap * ring) } }.firstOrNull(clear) ?: home
            placed += spot
            spot
        }
    }
}
