package com.example.scannertranslator.ui.camera

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NoPhotography
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.scannertranslator.R
import com.example.scannertranslator.ScannerApp
import com.example.scannertranslator.domain.model.ScanResult
import com.example.scannertranslator.ui.onboarding.CAMERA_TOUR_HINT
import com.example.scannertranslator.ui.onboarding.SpotlightOverlay
import com.example.scannertranslator.ui.onboarding.TourStep
import com.example.scannertranslator.ui.onboarding.TourTarget
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private val FOCUS_RING_SIZE = 56.dp
private const val FOCUS_RING_DURATION_MS = 900L

@Composable
fun CameraScreen(
    onScanReady: (ScanResult) -> Unit,
    onHistoryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as ScannerApp
    val viewModel: CameraViewModel = viewModel(
        factory = CameraViewModel.factory(
            scanStorage = app.container.scanStorage,
            ocrEngine = app.container.ocrEngine
        )
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val onboardingStore = app.container.onboardingStore
    var showTour by rememberSaveable {
        mutableStateOf(!onboardingStore.isHintShown(CAMERA_TOUR_HINT))
    }
    var tourIndex by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(uiState.scan) {
        uiState.scan?.let { scan ->
            viewModel.consumeScan()
            onScanReady(scan)
        }
    }

    var hasPermission by rememberSaveable {
        mutableStateOf(context.hasCameraPermission())
    }
    var requestAttempted by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) viewModel.onGalleryImagePicked(uri) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = context.hasCameraPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (!hasPermission && !requestAttempted) {
            requestAttempted = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (!hasPermission) {
        val activity = context.findActivity()
        val permanentlyDenied = requestAttempted &&
            (activity == null ||
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.CAMERA
                ))
        CameraPermissionContent(
            permanentlyDenied = permanentlyDenied,
            onRequest = {
                requestAttempted = true
                permissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onOpenSettings = { context.openAppSettings() },
            modifier = modifier
        )
        return
    }

    var session by remember { mutableStateOf<CameraSession?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var shutterRect by remember { mutableStateOf<Rect?>(null) }
    var galleryRect by remember { mutableStateOf<Rect?>(null) }
    var flashRect by remember { mutableStateOf<Rect?>(null) }
    var historyRect by remember { mutableStateOf<Rect?>(null) }
    val focusRingSizePx = with(LocalDensity.current) { FOCUS_RING_SIZE.toPx() }

    val tourSteps = buildList {
        add(
            TourStep(
                title = stringResource(R.string.camera_tour_shutter_title),
                text = stringResource(R.string.camera_tour_shutter_text),
                target = TourTarget.SHUTTER
            )
        )
        add(
            TourStep(
                title = stringResource(R.string.camera_tour_gallery_title),
                text = stringResource(R.string.camera_tour_gallery_text),
                target = TourTarget.GALLERY
            )
        )
        if (session?.hasFlashUnit() == true) {
            add(
                TourStep(
                    title = stringResource(R.string.camera_tour_flash_title),
                    text = stringResource(R.string.camera_tour_flash_text),
                    target = TourTarget.FLASH
                )
            )
        }
        add(
            TourStep(
                title = stringResource(R.string.camera_tour_history_title),
                text = stringResource(R.string.camera_tour_history_text),
                target = TourTarget.HISTORY
            )
        )
    }
    val currentTourStep = tourSteps.getOrNull(tourIndex)
    val currentTourRect = when (currentTourStep?.target) {
        TourTarget.SHUTTER -> shutterRect
        TourTarget.GALLERY -> galleryRect
        TourTarget.FLASH -> flashRect
        TourTarget.HISTORY -> historyRect
        null -> null
    }
    val finishTour = {
        onboardingStore.markHintShown(CAMERA_TOUR_HINT)
        showTour = false
    }

    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            delay(FOCUS_RING_DURATION_MS)
            focusPoint = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        CameraPreview(
            onSessionReady = {
                session = it
                if (it == null) torchEnabled = false
            },
            onCameraError = viewModel::onCameraError,
            onPreviewTap = { offset ->
                session?.focusAt(offset.x, offset.y)
                focusPoint = offset
            },
            modifier = Modifier.fillMaxSize()
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (session?.hasFlashUnit() == true) {
                FilledTonalIconButton(
                    onClick = {
                        val newValue = !torchEnabled
                        session?.setTorchEnabled(newValue)
                        torchEnabled = newValue
                    },
                    modifier = Modifier.onGloballyPositioned {
                        flashRect = it.boundsInRoot()
                    }
                ) {
                    Icon(
                        imageVector = if (torchEnabled) {
                            Icons.Outlined.FlashOff
                        } else {
                            Icons.Outlined.FlashOn
                        },
                        contentDescription = stringResource(
                            if (torchEnabled) R.string.camera_torch_off else R.string.camera_torch_on
                        )
                    )
                }
            }
            FilledTonalIconButton(
                onClick = onHistoryClick,
                modifier = Modifier.onGloballyPositioned {
                    historyRect = it.boundsInRoot()
                }
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = stringResource(R.string.nav_history)
                )
            }
        }

        focusPoint?.let { point ->
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (point.x - focusRingSizePx / 2f).roundToInt(),
                            (point.y - focusRingSizePx / 2f).roundToInt()
                        )
                    }
                    .size(FOCUS_RING_SIZE)
                    .border(2.dp, Color.White, CircleShape)
            )
        }

        if (uiState.isProcessing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Color.White)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.camera_processing),
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                FilledTonalIconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    },
                    enabled = !uiState.isProcessing,
                    modifier = Modifier
                        .size(56.dp)
                        .onGloballyPositioned { galleryRect = it.boundsInRoot() }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = stringResource(R.string.camera_gallery)
                    )
                }
                FilledIconButton(
                    onClick = {
                        val camera = session
                        if (camera == null) {
                            viewModel.onCaptureUnavailable(
                                context.getString(R.string.camera_not_ready)
                            )
                        } else {
                            viewModel.onShutterPressed()
                            runCatching {
                                camera.takePicture(
                                    onSuccess = viewModel::onImageCaptured,
                                    onError = viewModel::onCameraError
                                )
                            }.onFailure(viewModel::onCameraError)
                        }
                    },
                    enabled = !uiState.isProcessing && session != null,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(76.dp)
                        .onGloballyPositioned { shutterRect = it.boundsInRoot() }
                ) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = stringResource(R.string.camera_shutter),
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
        }

        uiState.errorMessage?.let { message ->
            ErrorBanner(
                message = message,
                onDismiss = viewModel::dismissError,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 16.dp, start = 16.dp, end = 16.dp)
            )
        }

        if (showTour && currentTourStep != null && currentTourRect != null) {
            SpotlightOverlay(
                rect = currentTourRect,
                step = currentTourStep,
                stepIndex = tourIndex,
                stepCount = tourSteps.size,
                onNext = {
                    if (tourIndex >= tourSteps.lastIndex) {
                        finishTour()
                    } else {
                        tourIndex += 1
                    }
                },
                onSkip = finishTour
            )
        }
    }
}

@Composable
private fun CameraPreview(
    onSessionReady: (CameraSession?) -> Unit,
    onCameraError: (Throwable) -> Unit,
    onPreviewTap: (Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnPreviewTap by rememberUpdatedState(onPreviewTap)
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures { offset -> currentOnPreviewTap(offset) }
        }
    )

    DisposableEffect(previewView, lifecycleOwner) {
        lateinit var session: CameraSession
        session = CameraSession(
            context = context,
            lifecycleOwner = lifecycleOwner,
            previewView = previewView,
            onReady = { onSessionReady(session) },
            onError = onCameraError
        )
        session.start()
        onDispose {
            onSessionReady(null)
            session.shutdown()
        }
    }
}

@Composable
private fun CameraPermissionContent(
    permanentlyDenied: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.NoPhotography,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.camera_permission_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(
                if (permanentlyDenied) {
                    R.string.camera_permission_message_denied
                } else {
                    R.string.camera_permission_message
                }
            ),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = if (permanentlyDenied) onOpenSettings else onRequest) {
            Text(
                stringResource(
                    if (permanentlyDenied) {
                        R.string.camera_permission_open_settings
                    } else {
                        R.string.camera_permission_grant
                    }
                )
            )
        }
    }
}

@Composable
private fun ErrorBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.large,
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    }
}

private fun Context.hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

private fun Context.openAppSettings() {
    startActivity(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null)
        )
    )
}
