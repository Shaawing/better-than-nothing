package com.shaawing.betterthannothing.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shaawing.betterthannothing.ui.components.DashedHintCard
import com.shaawing.betterthannothing.ui.components.DinerLabel
import com.shaawing.betterthannothing.ui.theme.Diner
import com.shaawing.betterthannothing.ui.theme.DinerDimens

/** Placeholder until History is designed. */
@Composable
fun HistoryScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = DinerDimens.screenPadding)
            .padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(DinerDimens.sectionGap),
    ) {
        Column {
            DinerLabel("Every log, ever")
            Text("History", style = Diner.type.screenTitle, color = Diner.colors.ink)
        }
        DashedHintCard(
            text = "Your past logs will live here. Not built yet, but a placeholder is better than nothing.",
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
