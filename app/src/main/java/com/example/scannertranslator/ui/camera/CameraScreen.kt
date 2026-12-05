package com.example.scannertranslator.ui.camera

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.scannertranslator.R
import com.example.scannertranslator.ui.common.PlaceholderContent

@Composable
fun CameraScreen(modifier: Modifier = Modifier) {
    PlaceholderContent(
        icon = Icons.Outlined.PhotoCamera,
        title = stringResource(R.string.camera_placeholder_title),
        subtitle = stringResource(R.string.camera_placeholder_subtitle),
        modifier = modifier
    )
}
