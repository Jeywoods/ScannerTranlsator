package com.example.scannertranslator.ui.history

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.scannertranslator.R
import com.example.scannertranslator.ui.common.PlaceholderContent

@Composable
fun HistoryScreen(modifier: Modifier = Modifier) {
    PlaceholderContent(
        icon = Icons.Outlined.History,
        title = stringResource(R.string.history_placeholder_title),
        subtitle = stringResource(R.string.history_placeholder_subtitle),
        modifier = modifier
    )
}
