package com.sovereignedge.shepherdspath.ui.sync

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sovereignedge.shepherdspath.GuideApp
import com.sovereignedge.shepherdspath.R
import com.sovereignedge.shepherdspath.sync.CatchupItem
import com.sovereignedge.shepherdspath.sync.XboxSync
import com.sovereignedge.shepherdspath.ui.common.AppIconButton
import com.sovereignedge.shepherdspath.ui.common.GroupLabel
import com.sovereignedge.shepherdspath.ui.common.Tile

/** Catch a playthrough up from Xbox achievements: explain, sign in, review what would be ticked, apply. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun XboxSyncScreen(app: GuideApp, onBack: () -> Unit) {
    val state by app.xbox.state.collectAsStateWithLifecycle()
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val leave = { if (state !is XboxSync.State.SigningIn && state !is XboxSync.State.Working) app.xbox.reset(); onBack() }

    Scaffold(
        topBar = { TopAppBar(title = { Text("XBOX SYNC") }, navigationIcon = { AppIconButton(R.drawable.ic_arrow_back, "Back", onClick = leave) }) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            when (val s = state) {
                XboxSync.State.Idle -> Intro(app.xbox.available, settings.activePlaythrough != 0L) { app.xbox.start(settings.activePlaythrough) }
                XboxSync.State.SigningIn -> Message(
                    "Finish signing in on Microsoft's page",
                    "Your browser has the Microsoft sign-in page open. When you are done there it brings you back here.",
                    "Cancel",
                ) { app.xbox.reset() }
                is XboxSync.State.Working -> Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(48.dp))
                    CircularProgressIndicator()
                    Spacer(Modifier.height(16.dp))
                    Text(s.what, style = MaterialTheme.typography.bodyLarge)
                }
                is XboxSync.State.Review -> SyncReview(s.gamertag, s.unlocked, s.items, onApply = { app.xbox.apply(s, it) }, onCancel = { app.xbox.reset() })
                is XboxSync.State.Done -> Message(
                    if (s.ticked == 0) "Nothing was changed" else "Ticked ${s.ticked} ${if (s.ticked == 1) "entry" else "entries"}",
                    "Achievements only mark big milestones, so tick anything since your last one by hand. You can undo any tick on its page.",
                    "Done",
                ) { app.xbox.reset(); onBack() }
                is XboxSync.State.Failed -> Message("Sync did not finish", s.message, "Try again") { app.xbox.reset() }
            }
        }
    }
}

@Composable
private fun Intro(available: Boolean, hasPlaythrough: Boolean, onStart: () -> Unit) {
    Column(Modifier.padding(16.dp)) {
        Tile(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("Catch up from your achievements", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Sign in with the Microsoft account you play on and the app reads which Cult of the Lamb achievements you have unlocked. " +
                        "An achievement for finishing a main quest proves every main quest before it is done, so those can be ticked for you.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "What to expect: achievements mark milestones, not every quest, so this gets you to your last milestone and no further. " +
                        "You see the list before anything is ticked. You sign in on Microsoft's own page; the app never sees your password, " +
                        "reads only your achievements for this game, and keeps nothing from your account afterwards.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                when {
                    !available -> Text("This build was made without Xbox sign-in set up, so sync is switched off.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    !hasPlaythrough -> Text("Start a playthrough first: sync ticks quests in the playthrough you have open.", style = MaterialTheme.typography.bodyMedium)
                    else -> Button(onClick = onStart) { Text("Sign in with Microsoft") }
                }
            }
        }
        Text(
            "Not affiliated with Microsoft or Xbox.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp, start = 4.dp),
        )
    }
}

@Composable
internal fun Message(title: String, body: String, action: String, onAction: () -> Unit) {
    Column(Modifier.padding(16.dp)) {
        Tile(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(body, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(16.dp))
                OutlinedButton(onClick = onAction) { Text(action) }
            }
        }
    }
}

/** What a sync would tick, grouped by the achievement that proves it, for the player to confirm. Shared by Xbox and Steam. */
@Composable
internal fun SyncReview(who: String, unlocked: Int, items: List<CatchupItem>, onApply: (Set<Long>) -> Unit, onCancel: () -> Unit) {
    var chosen by remember(items) { mutableStateOf(items.map { it.entry.id }.toSet()) }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(
                listOfNotNull(who.takeIf { it.isNotBlank() }, "$unlocked achievements unlocked").joinToString("  ·  "),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                if (items.isEmpty()) "Nothing new to tick: either you are already caught up, or none of your achievements marks a point in the story yet."
                else "These are proven done by your achievements. Untick any you would rather leave.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyColumn(Modifier.weight(1f)) {
            items.groupBy { it.because }.forEach { (achievement, items) ->
                item(key = "h:$achievement") { GroupLabel("From “$achievement”") }
                items(items, key = { it.entry.id }) { item ->
                    val id = item.entry.id
                    Row(
                        Modifier.fillMaxWidth().clickable { chosen = if (id in chosen) chosen - id else chosen + id }.padding(horizontal = 12.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = id in chosen, onCheckedChange = { chosen = if (it) chosen + id else chosen - id })
                        Column {
                            Text(item.entry.title, style = MaterialTheme.typography.bodyLarge)
                            Text(item.entry.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(16.dp)) {
            OutlinedButton(onClick = onCancel) { Text("Cancel") }
            Spacer(Modifier.weight(1f))
            Button(enabled = chosen.isNotEmpty(), onClick = { onApply(chosen) }) { Text("Tick ${chosen.size}") }
        }
    }
}
