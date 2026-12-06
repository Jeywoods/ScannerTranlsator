package com.example.scannertranslator.ui.result

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.scannertranslator.R
import com.example.scannertranslator.ScannerApp
import com.example.scannertranslator.domain.model.Language
import com.example.scannertranslator.domain.model.Languages
import com.example.scannertranslator.domain.model.TextBlock
import com.example.scannertranslator.domain.model.TranslationOrigin
import com.example.scannertranslator.ui.common.PlaceholderContent
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val app = context.applicationContext as ScannerApp
    val viewModel: ResultViewModel = viewModel(
        factory = ResultViewModel.factory(
            scanSessionHolder = app.container.scanSessionHolder,
            translationRepository = app.container.translationRepository,
            historyRepository = app.container.historyRepository,
            ttsController = app.container.ttsController
        )
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val textFieldBringIntoView = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(uiState.ttsMessage) {
        uiState.ttsMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.consumeTtsMessage()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.result_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        val scan = uiState.scan
        if (scan == null) {
            PlaceholderContent(
                icon = Icons.Outlined.Description,
                title = stringResource(R.string.result_empty_title),
                subtitle = stringResource(R.string.result_empty_subtitle),
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AsyncImage(
                model = File(scan.imagePath).toUri(),
                contentDescription = stringResource(R.string.result_photo),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp)
                    .clip(MaterialTheme.shapes.medium)
            )

            LanguagePairRow(
                source = uiState.sourceLanguage,
                target = uiState.targetLanguage,
                detected = uiState.detectedLanguage,
                onSourceSelected = viewModel::onSourceLanguageSelected,
                onTargetSelected = viewModel::onTargetLanguageSelected
            )

            OutlinedTextField(
                value = uiState.editableText,
                onValueChange = viewModel::onTextChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(textFieldBringIntoView)
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused) {
                            coroutineScope.launch {
                                delay(120)
                                textFieldBringIntoView.bringIntoView()
                            }
                        }
                    },
                label = { Text(stringResource(R.string.result_text_label)) },
                minLines = 6,
                maxLines = 12,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                )
            )

            Button(
                onClick = viewModel::translate,
                enabled = uiState.editableText.isNotBlank() && !uiState.isTranslating,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.isTranslating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.result_translating))
                } else {
                    Text(stringResource(R.string.result_translate))
                }
            }

            uiState.translationError?.let { message ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        TextButton(onClick = viewModel::translate) {
                            Text(stringResource(R.string.result_retry))
                        }
                    }
                }
            }

            uiState.translation?.let { translation ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.result_translation_title),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            val originLabel = when (uiState.translationOrigin) {
                                TranslationOrigin.CACHE -> stringResource(R.string.result_translation_cache)
                                TranslationOrigin.OFFLINE -> stringResource(R.string.result_translation_offline)
                                else -> null
                            }
                            originLabel?.let { label ->
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            IconButton(onClick = { viewModel.speak(translation) }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                                    contentDescription = stringResource(R.string.result_speak)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = translation,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.result_blocks_title),
                style = MaterialTheme.typography.titleMedium
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                scan.blocks.forEach { block ->
                    BlockCard(
                        block = block,
                        state = uiState.blockTranslations[block.id],
                        onTranslate = { viewModel.translateBlock(block) },
                        onSpeak = viewModel::speak
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguagePairRow(
    source: Language,
    target: Language,
    detected: Language?,
    onSourceSelected: (Language) -> Unit,
    onTargetSelected: (Language) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LanguageSelector(
                text = if (source.isAuto && detected != null) {
                    "${source.displayName}: ${detected.displayName}"
                } else {
                    source.displayName
                },
                options = Languages.sourceOptions,
                onSelected = onSourceSelected,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.result_language_arrow),
                style = MaterialTheme.typography.titleMedium
            )
            LanguageSelector(
                text = target.displayName,
                options = Languages.targetOptions,
                onSelected = onTargetSelected,
                modifier = Modifier.weight(1f)
            )
        }
        if (source.isAuto) {
            Text(
                text = detected?.let {
                    stringResource(R.string.result_detected_language, it.displayName)
                } ?: stringResource(R.string.result_language_auto_hint),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LanguageSelector(
    text: String,
    options: List<Language>,
    onSelected: (Language) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Filled.ArrowDropDown,
                contentDescription = null
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { language ->
                DropdownMenuItem(
                    text = { Text(language.displayName) },
                    onClick = {
                        expanded = false
                        onSelected(language)
                    }
                )
            }
        }
    }
}

@Composable
private fun BlockCard(
    block: TextBlock,
    state: BlockTranslationState?,
    onTranslate: () -> Unit,
    onSpeak: (String) -> Unit
) {
    Surface(
        onClick = onTranslate,
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = block.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            when (state) {
                null -> {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.result_block_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                BlockTranslationState.Loading -> {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.result_translating),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                is BlockTranslationState.Success -> {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val originLabel = when (state.origin) {
                                TranslationOrigin.CACHE -> stringResource(R.string.result_translation_cache)
                                TranslationOrigin.OFFLINE -> stringResource(R.string.result_translation_offline)
                                TranslationOrigin.NETWORK -> null
                            }
                            originLabel?.let { label ->
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { onSpeak(state.text) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = stringResource(R.string.result_speak)
                            )
                        }
                    }
                }

                is BlockTranslationState.Error -> {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(onClick = onTranslate) {
                        Text(stringResource(R.string.result_retry))
                    }
                }
            }
        }
    }
}
