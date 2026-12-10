package com.sovereignedge.shepherdspath.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sovereignedge.shepherdspath.GuideApp
import com.sovereignedge.shepherdspath.R
import com.sovereignedge.shepherdspath.data.Entry
import com.sovereignedge.shepherdspath.data.Kind
import kotlinx.coroutines.flow.map

/**
 * Spoiler cover for "hide the story ahead". A story mission past the next one keeps its name and write-up covered
 * until the player taps it; once revealed it stays revealed everywhere (list, map, page) until the app is closed.
 */
object Spoilers {
    private val revealed = mutableStateListOf<Long>()

    fun reveal(id: Long) { if (id !in revealed) revealed += id }

    fun isRevealed(id: Long) = id in revealed
}

/**
 * Whether an entry is story still ahead of the player that the active playthrough asks to hide. Story missions are
 * in play order, so anything past the first unticked one is ahead.
 */
@Composable
fun rememberStoryAhead(app: GuideApp): (Entry) -> Boolean {
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val playthrough = settings.activePlaythrough
    val playthroughs by remember { app.repo.playthroughs() }.collectAsStateWithLifecycle(null)
    val missionsState by remember(playthrough) {
        app.repo.entries(Kind.MISSION, playthrough).map { playthrough to it }
    }.collectAsStateWithLifecycle(null)
    val loadedMissions = missionsState?.takeIf { it.first == playthrough }?.second
    return { entry ->
        if (playthrough <= 0L || entry.kind != Kind.MISSION || entry.done || Spoilers.isRevealed(entry.id)) {
            false
        } else {
            val loadedPlaythroughs = playthroughs
            if (loadedPlaythroughs == null) {
                true
            } else {
                val hide = loadedPlaythroughs.firstOrNull { it.id == playthrough }?.setup?.hideAhead == true
                if (!hide) {
                    false
                } else if (loadedMissions == null) {
                    true
                } else {
                    val next = loadedMissions.firstOrNull { !it.done }?.sort
                    next != null && entry.sort > next
                }
            }
        }
    }
}

/** The covered row: says a spoiler is there and reveals it on a tap. */
@Composable
fun SpoilerRow(modifier: Modifier = Modifier, onReveal: () -> Unit) {
    Row(
        modifier.fillMaxWidth().clickable(onClickLabel = "Reveal spoiler", onClick = onReveal).padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AppIcon(R.drawable.ic_flag, null, Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text("Story ahead", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Tap to reveal spoilers", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}
