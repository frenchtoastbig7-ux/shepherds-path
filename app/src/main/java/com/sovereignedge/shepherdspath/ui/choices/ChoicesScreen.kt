package com.sovereignedge.shepherdspath.ui.choices

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sovereignedge.shepherdspath.GuideApp
import com.sovereignedge.shepherdspath.R
import com.sovereignedge.shepherdspath.data.Choice
import com.sovereignedge.shepherdspath.data.Choices
import com.sovereignedge.shepherdspath.ui.common.AppIconButton
import com.sovereignedge.shepherdspath.ui.common.EmptyState
import com.sovereignedge.shepherdspath.ui.common.GroupLabel
import com.sovereignedge.shepherdspath.ui.common.Tile
import kotlinx.coroutines.launch

/**
 * The doctrine planner: every doctrine tier and its two picks, plus the story decisions. The player taps the option
 * they took; doctrine effects are shown, story outcomes stay covered until asked for.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChoicesScreen(app: GuideApp, onBack: () -> Unit) {
    val context = LocalContext.current
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val playthrough = settings.activePlaythrough
    val picked by remember(playthrough) { app.repo.choices(playthrough) }.collectAsStateWithLifecycle(emptyMap())
    val all = remember { Choices.all(context) }
    val revealed = remember { mutableStateListOf<String>() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = { TopAppBar(title = { Text("DOCTRINES") }, navigationIcon = { AppIconButton(R.drawable.ic_arrow_back, "Back", onClick = onBack) }) },
    ) { padding ->
        if (all.isEmpty() || playthrough == 0L) {
            EmptyState(
                R.drawable.ic_flag,
                if (playthrough == 0L) "No playthrough open" else "No doctrines in this guide",
                if (playthrough == 0L) "Start a playthrough to plan your doctrines." else "This version of the guide carries no doctrine picks yet.",
                Modifier.padding(padding),
            )
            return@Scaffold
        }
        val groups = Choices.GROUPS.mapNotNull { (key, label) ->
            all.filter { it.affects.first() == key }.takeIf { it.isNotEmpty() }?.let { label to it }
        } + all.filter { it.affects.first() !in Choices.GROUPS }.takeIf { it.isNotEmpty() }?.let { listOf("Other decisions" to it) }.orEmpty()
        LazyColumn(Modifier.padding(top = padding.calculateTopPadding()).fillMaxSize().navigationBarsPadding()) {
            item {
                val doctrines = all.filter { it.affects.first() !in Choices.SPOILER_GROUPS }
                val chosen = doctrines.count { it.id in picked }
                Tile(Modifier.fillMaxWidth().padding(16.dp), tone = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.padding(20.dp)) {
                        Text("DOCTRINE PLANNER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text("$chosen of ${doctrines.size} tiers chosen", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Each tier offers two picks and you only get one. Tap the one you took, or the one you plan to take.",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            groups.forEach { (label, choices) ->
                item(key = "g:$label") { GroupLabel(label) }
                items(choices, key = { it.id }) { choice ->
                    ChoiceCard(
                        choice = choice,
                        picked = picked[choice.id],
                        revealed = choice.id in revealed || choice.affects.first() !in Choices.SPOILER_GROUPS,
                        onReveal = { revealed += choice.id },
                        onPick = { option ->
                            scope.launch {
                                val same = picked[choice.id] == option.id
                                app.repo.setChoice(playthrough, choice.id, if (same) null else option.id, if (same) "" else "${choice.quest}: ${option.label}")
                            }
                        },
                    )
                }
            }
            item { Spacer(Modifier.height(32.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceCard(choice: Choice, picked: String?, revealed: Boolean, onReveal: () -> Unit, onPick: (Choice.Option) -> Unit) {
    Tile(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(choice.quest.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            Text(choice.prompt, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                choice.options.forEach { option ->
                    FilterChip(selected = picked == option.id, onClick = { onPick(option) }, label = { Text(option.label) })
                }
            }
            val withOutcome = choice.options.filter { it.outcome.isNotBlank() }
            if (withOutcome.isNotEmpty()) {
                if (revealed) {
                    withOutcome.forEach { option ->
                        Text(
                            "${option.label}: ${option.outcome}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (picked == option.id) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                } else {
                    Text(
                        "What each leads to (spoiler)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable(onClick = onReveal).padding(top = 6.dp),
                    )
                }
            }
        }
    }
}
