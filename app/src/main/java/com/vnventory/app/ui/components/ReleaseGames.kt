package com.vnventory.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vnventory.app.R
import com.vnventory.app.domain.model.ReleaseInfo
import com.vnventory.app.ui.text.uiTitle

private const val PREVIEW_SIZE = 3

@Composable
internal fun ReleaseGameCountTag(count: Int?) {
    if (count != null && count > 1) {
        Tag(text = pluralStringResource(R.plurals.release_game_count, count, count), emphasized = true)
    }
}

/** 仅在选择列表里折叠长名单，确认页和收藏详情直接列出全部作品。 */
@Composable
internal fun ReleaseGameList(release: ReleaseInfo?, compact: Boolean = false) {
    if (release == null || release.includedVns.size < 2) return
    val games = release.includedVns
    var expanded by rememberSaveable(release.id) { mutableStateOf(false) }
    val preview = compact && games.size > PREVIEW_SIZE
    Column(
        Modifier.fillMaxWidth().padding(top = if (compact) 6.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 6.dp),
    ) {
        val visible = if (preview && !expanded) games.take(PREVIEW_SIZE) else games
        visible.forEachIndexed { index, game ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.release_game_number, index + 1),
                    modifier = Modifier.widthIn(min = 18.dp).alignByBaseline(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    game.uiTitle(),
                    modifier = Modifier.weight(1f).alignByBaseline(),
                    style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                )
            }
        }
        if (preview) {
            val remaining = games.size - PREVIEW_SIZE
            TextButton(onClick = { expanded = !expanded }) {
                Text(
                    if (expanded) stringResource(R.string.release_games_collapse)
                    else pluralStringResource(R.plurals.release_games_expand, remaining, remaining),
                )
            }
        }
    }
}
