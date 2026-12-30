package com.example.ui.scanner

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.camera2.CaptureRequest
import android.net.Uri
import android.provider.Settings
import android.util.Size as AndroidSize
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SurfaceCard
import com.example.util.ExpiryDateParser
import com.example.util.ExpiryParseResult
import com.example.util.HapticsHelper
import com.example.util.StockFormatters
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun ExpiryDateScannerScreen(
    onDateConfirmed: (isoDate: String, isMonthEndAssumed: Boolean) -> Unit,
    onManualEntry: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val textRecognizer = remember {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    DisposableEffect(Unit) {
        onDispose { textRecognizer.close() }
    }

    var isReading by remember { mutableStateOf(false) }
    var parseResult by remember { mutableStateOf<ExpiryParseResult?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingCaptureFile by remember { mutableStateOf<File?>(null) }

    val handleRecognizedText: (String) -> Unit = remember(context) {
        { text ->
            val result = ExpiryDateParser.parse(text)
            if (result is ExpiryParseResult.Clear) {
                HapticsHelper.vibrateScanSuccess(context)
            }
            parseResult = result
            isReading = false
        }
    }

    val decodeFromUri: (Uri, File?) -> Unit = { uri, tempFile ->
        isReading = true
        parseResult = null
        previewBitmap = decodeThumbnailBitmap(context, uri)
        runCatching {
            val image = InputImage.fromFilePath(context, uri)
            textRecognizer.process(image)
                .addOnSuccessListener { visionText ->
                    handleRecognizedText(visionText.text)
                }
                .addOnFailureListener {
                    isReading = false
                    parseResult = ExpiryParseResult.Unclear(
                        reason = context.getString(R.string.expiry_unclear_default),
                    )
                }
                .addOnCompleteListener {
                    runCatching { tempFile?.delete() }
                }
        }.onFailure {
            isReading = false
            parseResult = ExpiryParseResult.Unclear(
                reason = context.getString(R.string.expiry_unclear_default),
            )
            runCatching { tempFile?.delete() }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { saved ->
        val file = pendingCaptureFile
        pendingCaptureFile = null
        if (saved && file != null && file.exists()) {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            decodeFromUri(uri, file)
        } else {
            runCatching { file?.delete() }
        }
    }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            decodeFromUri(uri, null)
        }
    }

    val launchCameraPhoto: () -> Unit = {
        runCatching {
            val photoDir = File(context.cacheDir, "scanner_photos").apply { mkdirs() }
            val tempFile = File.createTempFile("exp_", ".jpg", photoDir)
            pendingCaptureFile = tempFile
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                tempFile,
            )
            takePictureLauncher.launch(uri)
        }.onFailure {
            parseResult = ExpiryParseResult.Unclear(
                reason = context.getString(R.string.expiry_unclear_default),
            )
        }
    }

    val launchPickPhoto: () -> Unit = {
        pickPhotoLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionAttempted by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionAttempted = true
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionAttempted) {
            permissionAttempted = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val activity = remember(context) { context.findActivity() }
    val showOpenSettings = !hasCameraPermission &&
        permissionAttempted &&
        activity != null &&
        !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)

    Box(modifier = Modifier.fillMaxSize()) {
        if (hasCameraPermission) {
            ExpiryCameraPreview(
                textRecognizer = textRecognizer,
                isReading = isReading,
                isDialogOpen = parseResult != null,
                onStartReading = { snapshot ->
                    previewBitmap = snapshot
                    isReading = true
                },
                onTextRead = handleRecognizedText,
                onReadError = {
                    isReading = false
                    parseResult = ExpiryParseResult.Unclear(
                        reason = context.getString(R.string.expiry_unclear_default),
                    )
                },
                onTakePhoto = launchCameraPhoto,
                onPickPhoto = launchPickPhoto,
                onManualEntry = onManualEntry,
                onClose = onClose,
            )
        } else {
            ExpiryPermissionFallback(
                showOpenSettings = showOpenSettings,
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onOpenSettings = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    runCatching { context.startActivity(intent) }
                },
                onTakePhoto = launchCameraPhoto,
                onPickPhoto = launchPickPhoto,
                onManualEntry = onManualEntry,
                onClose = onClose,
            )
        }

        if (isReading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = stringResource(R.string.expiry_reading_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }

    // Confirmation or Unclear dialogs (with photo thumbnail side-by-side next to scanned date)
    when (val result = parseResult) {
        is ExpiryParseResult.Clear -> {
            val statusColors = com.example.ui.theme.LocalStatusColors.current
            AlertDialog(
                onDismissRequest = { parseResult = null },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                title = { Text(stringResource(R.string.expiry_confirm_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Photo thumbnail next to scanned DD/MM/YYYY date
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            previewBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = stringResource(R.string.cd_expiry_scan_preview),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(88.dp)
                                        .clip(MaterialTheme.shapes.medium)
                                        .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
                                        .testTag("expiry_preview_thumbnail"),
                                )
                            }
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = StockFormatters.formatDisplayDate(result.isoDate),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = "DD/MM/YYYY",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                    )
                                }
                            }
                        }

                        if (result.isMonthEndAssumed) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = statusColors.soonBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, statusColors.soonFg.copy(alpha = 0.4f), MaterialTheme.shapes.small)
                                    .testTag("expiry_assumed_month_end_banner"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.expiry_assumed_month_end_badge),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = statusColors.soonFg,
                                    )
                                    Text(
                                        text = stringResource(R.string.expiry_assumed_month_end_note),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = statusColors.soonFg,
                                    )
                                }
                            }
                        }

                        Text(
                            text = "${stringResource(R.string.expiry_rule_label)}: ${result.explanation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${stringResource(R.string.expiry_detected_text_label)}: \"${result.matchedText}\"",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            parseResult = null
                            onDateConfirmed(result.isoDate, result.isMonthEndAssumed)
                        },
                        modifier = Modifier.testTag("confirm_scanned_expiry_button"),
                    ) {
                        Text(stringResource(R.string.expiry_confirm_use_button))
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = {
                                parseResult = null
                                previewBitmap = null
                            },
                            modifier = Modifier.testTag("rescan_expiry_button"),
                        ) {
                            Text(stringResource(R.string.expiry_rescan_button))
                        }
                        TextButton(
                            onClick = {
                                parseResult = null
                                previewBitmap = null
                                onManualEntry()
                            },
                            modifier = Modifier.testTag("manual_expiry_from_dialog_button"),
                        ) {
                            Text(stringResource(R.string.expiry_type_manually_button))
                        }
                    }
                },
            )
        }

        is ExpiryParseResult.Unclear -> {
            AlertDialog(
                onDismissRequest = { parseResult = null },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.HelpOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                },
                title = { Text(stringResource(R.string.expiry_unclear_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        previewBitmap?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = stringResource(R.string.cd_expiry_scan_preview),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
                            )
                        }
                        Text(
                            text = result.reason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        result.detectedSnippet?.takeIf { it.isNotBlank() }?.let { snippet ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = snippet,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            parseResult = null
                            previewBitmap = null
                            onManualEntry()
                        },
                        modifier = Modifier.testTag("unclear_type_manually_button"),
                    ) {
                        Text(stringResource(R.string.expiry_type_manually_button))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            parseResult = null
                            previewBitmap = null
                        },
                        modifier = Modifier.testTag("rescan_expiry_button"),
                    ) {
                        Text(stringResource(R.string.expiry_rescan_button))
                    }
                },
            )
        }

        null -> Unit
    }
}

@OptIn(ExperimentalCamera2Interop::class)
@Composable
private fun ExpiryCameraPreview(
    textRecognizer: TextRecognizer,
    isReading: Boolean,
    isDialogOpen: Boolean,
    onStartReading: (Bitmap?) -> Unit,
    onTextRead: (String) -> Unit,
    onReadError: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickPhoto: () -> Unit,
    onManualEntry: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val captureRequested = remember { AtomicBoolean(false) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var hasFlashUnit by remember { mutableStateOf(false) }
    var isTorchOn by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)

        cameraProviderFuture.addListener(
            {
                runCatching {
                    val provider = cameraProviderFuture.get()
                    val previewBuilder = Preview.Builder()
                    Camera2Interop.Extender(previewBuilder).setCaptureRequestOption(
                        CaptureRequest.CONTROL_AF_MODE,
                        CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE,
                    )
                    val preview = previewBuilder.build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }

                    val resolutionSelector = ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                AndroidSize(1280, 720),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                            )
                        )
                        .build()

                    val analysisBuilder = ImageAnalysis.Builder()
                        .setResolutionSelector(resolutionSelector)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    Camera2Interop.Extender(analysisBuilder).setCaptureRequestOption(
                        CaptureRequest.CONTROL_AF_MODE,
                        CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE,
                    )

                    val analysis = analysisBuilder.build().also { imageAnalysis ->
                        imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                            processExpiryFrame(
                                imageProxy = imageProxy,
                                recognizer = textRecognizer,
                                captureRequested = captureRequested,
                                onText = { text -> mainExecutor.execute { onTextRead(text) } },
                                onError = { mainExecutor.execute { onReadError() } },
                            )
                        }
                    }

                    provider.unbindAll()
                    val bound = provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis,
                    )
                    camera = bound
                    hasFlashUnit = bound.cameraInfo.hasFlashUnit()
                }.onFailure {
                    cameraError = context.getString(R.string.scanner_camera_error)
                }
            },
            mainExecutor,
        )

        onDispose {
            runCatching {
                if (isTorchOn) camera?.cameraControl?.enableTorch(false)
            }
            runCatching {
                if (cameraProviderFuture.isDone) cameraProviderFuture.get().unbindAll()
            }
            cameraExecutor.shutdown()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        if (cameraError == null) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(camera) {
                        detectTapGestures { offset ->
                            camera?.let { bound ->
                                runCatching {
                                    val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                                    val action = FocusMeteringAction.Builder(
                                        point,
                                        FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE,
                                    )
                                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                        .build()
                                    bound.cameraControl.startFocusAndMetering(action)
                                }
                            }
                        }
                    },
            )
            ExpiryGuideOverlay()
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.widthIn(max = 420.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Rounded.VideocamOff, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(36.dp))
                        Text(cameraError.orEmpty(), textAlign = TextAlign.Center)
                        Button(
                            onClick = onTakePhoto,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            Text(stringResource(R.string.scanner_take_photo_button))
                        }
                        OutlinedButton(
                            onClick = onManualEntry,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            Text(stringResource(R.string.expiry_type_manually_button))
                        }
                    }
                }
            }
        }

        // Top controls bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                    .testTag("expiry_scanner_close_button"),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close_scanner), tint = Color.White)
            }
            Text(
                text = stringResource(R.string.expiry_scanner_title),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
            if (hasFlashUnit && cameraError == null) {
                IconButton(
                    onClick = {
                        val next = !isTorchOn
                        isTorchOn = next
                        camera?.cameraControl?.enableTorch(next)
                    },
                    modifier = Modifier
                        .background(if (isTorchOn) BrandTeal else Color.Black.copy(alpha = 0.45f), CircleShape)
                        .testTag("expiry_scanner_torch_button"),
                ) {
                    Icon(
                        imageVector = if (isTorchOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                        contentDescription = stringResource(if (isTorchOn) R.string.cd_torch_off else R.string.cd_torch_on),
                        tint = Color.White,
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
        }

        if (cameraError == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.expiry_scanner_instruction),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.expiry_scanner_formats_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                )

                Button(
                    onClick = {
                        if (!isReading && !isDialogOpen && captureRequested.compareAndSet(false, true)) {
                            val snapshot = runCatching { previewView.bitmap }.getOrNull()
                            onStartReading(snapshot)
                        }
                    },
                    enabled = !isReading && !isDialogOpen,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 320.dp)
                        .height(54.dp)
                        .testTag("expiry_read_date_button"),
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.expiry_read_date_button),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onTakePhoto,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.5f),
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.scanner_take_photo_button), style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onPickPhoto,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.5f),
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.scanner_pick_photo_button), style = MaterialTheme.typography.labelMedium)
                    }
                }

                TextButton(
                    onClick = onManualEntry,
                    modifier = Modifier.testTag("expiry_manual_entry_button"),
                ) {
                    Text(
                        text = stringResource(R.string.expiry_type_manually_button),
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpiryGuideOverlay() {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
        val boxWidth = (size.width * 0.86f).coerceAtMost(size.minDimension * 0.90f)
        val boxHeight = (boxWidth * 0.42f).coerceAtMost(size.height * 0.25f)
        val left = (size.width - boxWidth) / 2f
        val top = (size.height - boxHeight) / 2f - size.height * 0.08f
        val cornerRadius = CornerRadius(20f, 20f)

        drawRect(color = Color.Black.copy(alpha = 0.55f))
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(left, top),
            size = Size(boxWidth, boxHeight),
            cornerRadius = cornerRadius,
            blendMode = BlendMode.Clear,
        )

        val bracketLen = boxHeight * 0.30f
        val strokeWidth = 8f
        val accent = Color.White

        drawLine(accent, Offset(left, top + bracketLen), Offset(left, top + 10f), strokeWidth, StrokeCap.Round)
        drawLine(accent, Offset(left + 10f, top), Offset(left + bracketLen, top), strokeWidth, StrokeCap.Round)
        drawLine(accent, Offset(left + boxWidth, top + bracketLen), Offset(left + boxWidth, top + 10f), strokeWidth, StrokeCap.Round)
        drawLine(accent, Offset(left + boxWidth - 10f, top), Offset(left + boxWidth - bracketLen, top), strokeWidth, StrokeCap.Round)
        drawLine(accent, Offset(left, top + boxHeight - bracketLen), Offset(left, top + boxHeight - 10f), strokeWidth, StrokeCap.Round)
        drawLine(accent, Offset(left + 10f, top + boxHeight), Offset(left + bracketLen, top + boxHeight), strokeWidth, StrokeCap.Round)
        drawLine(accent, Offset(left + boxWidth, top + boxHeight - bracketLen), Offset(left + boxWidth, top + boxHeight - 10f), strokeWidth, StrokeCap.Round)
        drawLine(accent, Offset(left + boxWidth - 10f, top + boxHeight), Offset(left + boxWidth - bracketLen, top + boxHeight), strokeWidth, StrokeCap.Round)
    }
}

@OptIn(ExperimentalGetImage::class)
private fun processExpiryFrame(
    imageProxy: ImageProxy,
    recognizer: TextRecognizer,
    captureRequested: AtomicBoolean,
    onText: (String) -> Unit,
    onError: () -> Unit,
) {
    if (!captureRequested.compareAndSet(true, false)) {
        imageProxy.close()
        return
    }
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        onError()
        return
    }

    val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
    recognizer.process(inputImage)
        .addOnSuccessListener { visionText -> onText(visionText.text) }
        .addOnFailureListener { onError() }
        .addOnCompleteListener { imageProxy.close() }
}

@Composable
private fun ExpiryPermissionFallback(
    showOpenSettings: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickPhoto: () -> Unit,
    onManualEntry: () -> Unit,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(18.dp)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VideocamOff,
                        contentDescription = stringResource(R.string.cd_camera_permission),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(32.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.scanner_permission_title),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.expiry_permission_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = if (showOpenSettings) onOpenSettings else onRequestPermission,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = SurfaceCard,
                    ),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Text(
                        stringResource(
                            if (showOpenSettings) R.string.scanner_open_settings_button
                            else R.string.scanner_permission_grant_button
                        )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(onClick = onTakePhoto, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text(stringResource(R.string.scanner_take_photo_button))
                    }
                    OutlinedButton(onClick = onPickPhoto, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text(stringResource(R.string.scanner_pick_photo_button))
                    }
                }
                OutlinedButton(
                    onClick = onManualEntry,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Icon(Icons.Rounded.Keyboard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.expiry_type_manually_button))
                }
                TextButton(onClick = onClose) {
                    Text(stringResource(R.string.cancel_button))
                }
            }
        }
    }
}

private fun decodeThumbnailBitmap(context: Context, uri: Uri): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
    var sampleSize = 1
    while (maxDim / sampleSize > 512) {
        sampleSize *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
}.getOrNull()

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
