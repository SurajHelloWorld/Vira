package dev.vira.app.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.vira.app.data.repository.HistorySummary
import dev.vira.app.ui.components.ViraFileRow
import dev.vira.app.ui.glass.AnimatedSilkBackground
import dev.vira.app.ui.glass.LiquidGlassIconButton
import dev.vira.app.ui.glass.LiquidGlassSearchBar
import dev.vira.app.ui.theme.ViraDimensions
import dev.vira.app.ui.theme.ViraThemeTokens

@Composable
fun HistoryScreen(
    items: List<HistorySummary>,
    onBack: () -> Unit,
    onItemClick: (HistorySummary) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
    animationsEnabled: Boolean = true
) {
    val palette = ViraThemeTokens.palette
    var searchQuery by remember { mutableStateOf("") }
    var flaggedOnly by remember { mutableStateOf(false) }
    var newestFirst by remember { mutableStateOf(true) }
    var showClearDialog by remember { mutableStateOf(false) }

    val filtered = remember(items, searchQuery, flaggedOnly, newestFirst) {
        val q = searchQuery.trim().lowercase()
        val list = items.filter { item ->
            val matchesFlagged = !flaggedOnly || item.stats.flaggedCount > 0
            val matchesQuery = q.isEmpty() ||
                item.fileName.lowercase().contains(q) ||
                item.sha256.lowercase().contains(q)
            matchesFlagged && matchesQuery
        }
        if (newestFirst) list.sortedByDescending { it.scannedAtEpochMs }
        else list.sortedBy { it.scannedAtEpochMs }
    }

    AnimatedSilkBackground(
        animationsEnabled = animationsEnabled,
        intensity = 0.72f,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ViraDimensions.ScreenHorizontalPadding, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LiquidGlassIconButton(
                    onClick = onBack,
                    size = ViraDimensions.HeaderIconButtonSize
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.primaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = "History",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.primaryText,
                    modifier = Modifier.weight(1f)
                )
                if (items.isNotEmpty()) {
                    LiquidGlassIconButton(
                        onClick = { showClearDialog = true },
                        size = ViraDimensions.HeaderIconButtonSize
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = "Clear all history",
                            tint = palette.secondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = ViraDimensions.ScreenHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search file name or SHA-256"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = flaggedOnly,
                        onClick = { flaggedOnly = !flaggedOnly },
                        label = { Text("Flagged only") },
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.contrastingActionBg,
                            selectedLabelColor = palette.contrastingActionFg,
                            labelColor = palette.secondaryText
                        )
                    )
                    FilterChip(
                        selected = !newestFirst,
                        onClick = { newestFirst = !newestFirst },
                        label = { Text(if (newestFirst) "Newest first" else "Oldest first") },
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.contrastingActionBg,
                            selectedLabelColor = palette.contrastingActionFg,
                            labelColor = palette.secondaryText
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 72.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        tint = palette.mutedText,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = if (items.isEmpty()) "No scan history yet" else "No matching entries",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryText,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (items.isEmpty()) {
                            "Reports you check are stored locally so you can reopen them offline."
                        } else {
                            "Try clearing your search or filter."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedText,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        horizontal = ViraDimensions.ScreenHorizontalPadding,
                        vertical = 8.dp
                    )
                ) {
                    itemsIndexed(
                        items = filtered,
                        key = { _, entry -> entry.id }
                    ) { index, entry ->
                        ViraFileRow(
                            item = entry,
                            onClick = { onItemClick(entry) },
                            showDivider = index < filtered.lastIndex,
                            trailingSlot = {
                                IconButton(
                                    onClick = { onDeleteItem(entry.id) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete entry",
                                        tint = palette.mutedText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = if (palette.isDark) Color(0xFF16181E) else Color(0xFFF8F9FB),
            title = { Text("Clear all scan history?", color = palette.primaryText) },
            text = {
                Text(
                    "This removes all locally cached VirusTotal reports from your device. Your API key and settings will not be affected.",
                    color = palette.secondaryText
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showClearDialog = false
                    onClearAll()
                }) {
                    Text("Clear all", color = ViraThemeTokens.semantic.threat)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = palette.primaryText)
                }
            }
        )
    }
}
