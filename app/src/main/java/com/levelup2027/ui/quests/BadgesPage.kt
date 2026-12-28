package com.levelup2027.ui.quests

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.levelup2027.R
import com.levelup2027.domain.Badge
import com.levelup2027.ui.CardShape
import com.levelup2027.ui.OnReward
import com.levelup2027.ui.RewardYellow
import com.levelup2027.ui.TileGrid
import com.levelup2027.ui.formatDate
import com.levelup2027.ui.labelRes
import com.levelup2027.ui.life.LifeState

@Composable
fun BadgesPage(state: LifeState) {
    val earned = state.data.badges.associate { it.badgeId to it.date }
    val columns = if (LocalDensity.current.fontScale >= 1.3f) 1 else 2
    // Earned ones first.
    TileGrid(Badge.entries.sortedBy { if (it.id in earned) 0 else 1 }, columns) { badge, modifier ->
        Medal(badge, earned[badge.id], modifier)
    }
}

/** A yellow medal once earned; an outline with a lock until then. */
@Composable
private fun Medal(badge: Badge, date: Long?, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(CardShape)
            .background(colors.surface)
            .border(2.dp, colors.outlineVariant, CardShape)
            .padding(12.dp)
            .semantics(mergeDescendants = true) { },
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val circle = if (date == null) {
            Modifier.border(2.dp, colors.outline, CircleShape)
        } else {
            Modifier.background(RewardYellow, CircleShape)
        }
        Box(modifier = Modifier.size(64.dp).then(circle), contentAlignment = Alignment.Center) {
            Icon(
                painterResource(if (date == null) R.drawable.ic_lock else R.drawable.ic_medal),
                contentDescription = null,
                tint = if (date == null) colors.onSurfaceVariant else OnReward,
                modifier = Modifier.size(36.dp),
            )
        }
        Text(
            stringResource(badge.labelRes()),
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            if (date == null) {
                stringResource(R.string.badge_not_yet)
            } else {
                stringResource(R.string.badge_earned_on, formatDate(date))
            },
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )
    }
}
