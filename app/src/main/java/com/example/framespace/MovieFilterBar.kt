package com.example.framespace

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun MovieFilterBar(
    tab: MovieTab,
    filter: MovieFilter,
    genres: List<GenreDto>,
    onRegionChange: (String) -> Unit,
    onGenreChange: (Int?) -> Unit,
    onYearChange: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val yearOptions = listOf(
        null to "全部年份", "2025" to "2025", "2024" to "2024",
        "2023" to "2023", "2022" to "2022", "2020" to "2020"
    )
    val activeCount = countActiveFilters(tab, filter)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = { expanded = !expanded },
                    label = {
                        Text(if (expanded) "收起筛选" else "筛选")
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.FilterList, contentDescription = null)
                    }
                )
                if (!expanded && activeCount > 0) {
                    Text(
                        text = filterSummary(tab, filter, genres),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }
            IconButton(onClick = { expanded = !expanded }) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "收起" else "展开"
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Column(
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (tab == MovieTab.NOW_PLAYING) {
                    FilterRow(title = "地区") {
                        listOf("ALL" to "全部", "CN" to "国内", "US" to "北美").forEach { (value, label) ->
                            FilterChip(
                                selected = filter.region == value,
                                onClick = { onRegionChange(value) },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                if (genres.isNotEmpty()) {
                    FilterRow(title = "类型") {
                        FilterChip(
                            selected = filter.genreId == null,
                            onClick = { onGenreChange(null) },
                            label = { Text("全部") }
                        )
                        genres.forEach { genre ->
                            FilterChip(
                                selected = filter.genreId == genre.id,
                                onClick = { onGenreChange(genre.id) },
                                label = { Text(genre.name) }
                            )
                        }
                    }
                }

                FilterRow(title = "年份") {
                    yearOptions.forEach { (value, label) ->
                        FilterChip(
                            selected = filter.year == value,
                            onClick = { onYearChange(value) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    }
}

private fun countActiveFilters(tab: MovieTab, filter: MovieFilter): Int {
    var count = 0
    if (tab == MovieTab.NOW_PLAYING && filter.region != "ALL") count++
    if (filter.genreId != null) count++
    if (!filter.year.isNullOrBlank()) count++
    return count
}

private fun filterSummary(tab: MovieTab, filter: MovieFilter, genres: List<GenreDto>): String {
    val parts = mutableListOf<String>()
    if (tab == MovieTab.NOW_PLAYING && filter.region != "ALL") {
        parts += when (filter.region) {
            "CN" -> "国内"
            "US" -> "北美"
            else -> filter.region
        }
    }
    filter.genreId?.let { id ->
        genres.find { it.id == id }?.name?.let { parts += it }
    }
    filter.year?.let { parts += it }
    return parts.joinToString(" · ")
}

@Composable
private fun FilterRow(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            content()
        }
    }
}
