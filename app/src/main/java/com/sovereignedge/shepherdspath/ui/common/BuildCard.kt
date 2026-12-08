package com.sovereignedge.shepherdspath.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sovereignedge.shepherdspath.data.BuildAdvice

/** The part of a page written for this player's build: one short piece of advice per matching choice. */
@Composable
fun BuildCard(tips: List<BuildAdvice.Tip>, modifier: Modifier = Modifier) {
    if (tips.isEmpty()) return
    Tile(modifier.fillMaxWidth(), tone = MaterialTheme.colorScheme.primaryContainer) {
        Column(Modifier.padding(16.dp)) {
            Text("FOR YOUR BUILD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            tips.forEach { tip ->
                Spacer(Modifier.height(8.dp))
                Text(tip.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text(tip.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}
