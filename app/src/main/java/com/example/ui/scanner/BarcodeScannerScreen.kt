package com.example.ui.scanner

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.VideocamOff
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.DarkBrand
import com.example.ui.theme.SurfaceCard
import com.example.util.BarcodeValidationResult
import com.example.util.BarcodeValidator
import com.example.util.HapticsHelper
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.delay
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

private const val TIMEOUT_TIPS_DELAY_MS = 10_000L

@Composable
fun BarcodeScannerScreen(
    onBarcodeScanned: (String) -> Unit,
    onManualEntry: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val scanHandled = remember { AtomicBoolean(false) }

    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_DATA_MATRIX,
            )
            .build()
        BarcodeScanning.getClient(options)
    }

    DisposableEffect(Unit) {
        onDispose {
            barcodeScanner.close()
        }
    }

    var isProcessingPhoto by remember { mutableStateOf(false) }
    var photoMessage by remember { mutableStateOf<String?>(null) }
    var invalidCheckDigit by remember { mutableStateOf<BarcodeValidationResult.InvalidCheckDigit?>(null) }
    var pendingCaptureFile by remember { mutableStateOf<File?>(null) }

    val deliverResult: (String) -> Unit = remember(context, onBarcodeScanned) {
        { code ->
            if (scanHandled.compareAndSet(false, true)) {
                HapticsHelper.vibrateScanSuccess(context)
                onBarcodeScanned(code)
            }
        }
    }

    val handleDecodedResult: (BarcodeValidationResult) -> Unit = remember(deliverResult) {
        { result ->
            when (result) {
                is BarcodeValidationResult.Valid -> {
                    invalidCheckDigit = null
                    deliverResult(result.code)
                }
                is BarcodeValidationResult.InvalidCheckDigit -> {
                    // Reject invalid EAN/UPC check digit and prompt user to rescan.
                    invalidCheckDigit = result
                }
            }
        }
    }

    val decodeFromUri: (Uri, File?) -> Unit = { uri, tempFile ->
        isProcessingPhoto = true
        photoMessage = null
        invalidCheckDigit = null
        runCatching {
            val image = InputImage.fromFilePath(context, uri)
            barcodeScanner.process(image)
                .addOnSuccessListener { barcodes ->
                    val validation = extractFirstValidatedBarcode(barcodes)
                    if (validation != null) {
                        handleDecodedResult(validation)
                    } else {
                        photoMessage = context.getString(R.string.scanner_photo_not_found)
                    }
                }
                .addOnFailureListener {
                    photoMessage = context.getString(R.string.scanner_photo_error)
                }
                .addOnCompleteListener {
                    isProcessingPhoto = false
                    runCatching { tempFile?.delete() }
                }
        }.onFailure {
            isProcessingPhoto = false
            photoMessage = context.getString(R.string.scanner_photo_error)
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
            val tempFile = File.createTempFile("scan_", ".jpg", photoDir)
            pendingCaptureFile = tempFile
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                tempFile,
            )
            takePictureLauncher.launch(uri)
        }.onFailure {
            photoMessage = context.getString(R.string.scanner_photo_error)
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
            CameraBarcodePreview(
                barcodeScanner = barcodeScanner,
                scanHandled = scanHandled,
                pauseLiveScan = invalidCheckDigit != null,
                photoMessage = photoMessage,
                invalidCheckDigit = invalidCheckDigit,
                onDismissPhotoMessage = { photoMessage = null },
                onDismissInvalidBarcode = { invalidCheckDigit = null },
                onBarcodeResult = handleDecodedResult,
                onTakePhoto = launchCameraPhoto,
                onPickPhoto = launchPickPhoto,
                onManualEntry = onManualEntry,
                onClose = onClose,
            )
        } else {
            PermissionDeniedContent(
                showOpenSettings = showOpenSettings,
                photoMessage = photoMessage,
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

        if (isProcessingPhoto) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f)),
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
                            text = stringResource(R.string.scanner_photo_processing),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalCamera2Interop::class)
@Composable
private fun CameraBarcodePreview(
    barcodeScanner: BarcodeScanner,
    scanHandled: AtomicBoolean,
    pauseLiveScan: Boolean,
    photoMessage: String?,
    invalidCheckDigit: BarcodeValidationResult.InvalidCheckDigit?,
    onDismissPhotoMessage: () -> Unit,
    onDismissInvalidBarcode: () -> Unit,
    onBarcodeResult: (BarcodeValidationResult) -> Unit,
    onTakePhoto: () -> Unit,
    onPickPhoto: () -> Unit,
    onManualEntry: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentPauseLiveScan by rememberUpdatedState(pauseLiveScan)

    var camera by remember { mutableStateOf<Camera?>(null) }
    var hasFlashUnit by remember { mutableStateOf(false) }
    var isTorchOn by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var focusTapPoint by remember { mutableStateOf<Offset?>(null) }

    var showTimeoutTips by remember { mutableStateOf(false) }
    var timeoutResetKey by remember { mutableIntStateOf(0) }

    // Trigger helpful tips if no barcode is detected within 10 seconds.
    LaunchedEffect(timeoutResetKey, cameraError) {
        if (cameraError != null) return@LaunchedEffect
        showTimeoutTips = false
        delay(TIMEOUT_TIPS_DELAY_MS)
        if (!scanHandled.get()) {
            showTimeoutTips = true
        }
    }

    // Auto-clear visual focus ring shortly after tap-to-focus.
    LaunchedEffect(focusTapPoint) {
        if (focusTapPoint != null) {
            delay(750L)
            focusTapPoint = null
        }
    }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    val triggerCenterFocus: (Camera) -> Unit = remember(previewView) {
        { boundCamera ->
            runCatching {
                val factory = previewView.meteringPointFactory
                val point = factory.createPoint(
                    previewView.width / 2f,
                    previewView.height * 0.46f,
                )
                val action = FocusMeteringAction.Builder(
                    point,
                    FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE,
                )
                    .setAutoCancelDuration(3, TimeUnit.SECONDS)
                    .build()
                boundCamera.cameraControl.startFocusAndMetering(action)
            }
        }
    }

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
                            if (currentPauseLiveScan) {
                                imageProxy.close()
                                return@setAnalyzer
                            }
                            processBarcodeFrame(
                                imageProxy = imageProxy,
                                scanner = barcodeScanner,
                                scanHandled = scanHandled,
                                onValidated = { result ->
                                    mainExecutor.execute {
                                        onBarcodeResult(result)
                                    }
                                },
                            )
                        }
                    }

                    provider.unbindAll()
                    val boundCamera = provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis,
                    )
                    camera = boundCamera
                    hasFlashUnit = boundCamera.cameraInfo.hasFlashUnit()

                    previewView.post { triggerCenterFocus(boundCamera) }
                }.onFailure {
                    cameraError = context.getString(R.string.scanner_camera_error)
                }
            },
            mainExecutor,
        )

        onDispose {
            runCatching {
                if (isTorchOn) {
                    camera?.cameraControl?.enableTorch(false)
                }
            }
            runCatching {
                if (cameraProviderFuture.isDone) {
                    cameraProviderFuture.get().unbindAll()
                }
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
                            focusTapPoint = offset
                            camera?.let { boundCamera ->
                                runCatching {
                                    val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                                    val action = FocusMeteringAction.Builder(
                                        point,
                                        FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE,
                                    )
                                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                        .build()
                                    boundCamera.cameraControl.startFocusAndMetering(action)
                                }
                            }
                        }
                    },
            )
            ScannerReticleOverlay(focusTapPoint = focusTapPoint)
        } else {
            CameraUnavailableFallback(
                message = cameraError.orEmpty(),
                onTakePhoto = onTakePhoto,
                onPickPhoto = onPickPhoto,
                onManualEntry = onManualEntry,
            )
        }

        // Top controls bar: Close + Title + Torch (when flash is supported)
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
                    .testTag("scanner_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close_scanner),
                    tint = Color.White,
                )
            }

            Text(
                text = stringResource(R.string.scanner_title),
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
                        .background(
                            color = if (isTorchOn) BrandTeal else Color.Black.copy(alpha = 0.45f),
                            shape = CircleShape,
                        )
                        .testTag("scanner_torch_button"),
                ) {
                    Icon(
                        imageVector = if (isTorchOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                        contentDescription = stringResource(
                            if (isTorchOn) R.string.cd_torch_off else R.string.cd_torch_on
                        ),
                        tint = Color.White,
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
        }

        // Optional inline message from photo scan attempt
        AnimatedVisibility(
            visible = photoMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 72.dp, start = 20.dp, end = 20.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .testTag("scanner_photo_message"),
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = photoMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismissPhotoMessage) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_scanner),
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Invalid check-digit rescan prompt
        AnimatedVisibility(
            visible = invalidCheckDigit != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
        ) {
            invalidCheckDigit?.let { bad ->
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 400.dp)
                        .border(
                            width = 1.5.dp,
                            color = MaterialTheme.colorScheme.error,
                            shape = MaterialTheme.shapes.large,
                        )
                        .testTag("scanner_invalid_barcode_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.scanner_invalid_check_digit_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = stringResource(
                                R.string.scanner_invalid_check_digit_body_format,
                                bad.code,
                                bad.formatLabel,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = onDismissInvalidBarcode,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("scanner_rescan_button"),
                            ) {
                                Text(stringResource(R.string.scanner_rescan_button))
                            }
                            OutlinedButton(
                                onClick = {
                                    onDismissInvalidBarcode()
                                    onManualEntry()
                                },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Text(stringResource(R.string.scanner_manual_entry_button))
                            }
                        }
                    }
                }
            }
        }

        // 10-second timeout tips card
        AnimatedVisibility(
            visible = showTimeoutTips && invalidCheckDigit == null && cameraError == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = MaterialTheme.shapes.large,
                    )
                    .testTag("scanner_timeout_tips_card"),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = stringResource(R.string.scanner_timeout_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Text(
                        text = stringResource(R.string.scanner_timeout_tip_distance),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.scanner_timeout_tip_steady),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.scanner_timeout_tip_torch),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (hasFlashUnit && !isTorchOn) {
                        OutlinedButton(
                            onClick = {
                                isTorchOn = true
                                camera?.cameraControl?.enableTorch(true)
                                showTimeoutTips = false
                                timeoutResetKey++
                            },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("timeout_torch_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FlashOn,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.scanner_turn_on_torch_button))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onManualEntry,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("timeout_manual_entry_button"),
                        ) {
                            Text(stringResource(R.string.scanner_manual_entry_button))
                        }
                        OutlinedButton(
                            onClick = onTakePhoto,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("timeout_photo_button"),
                        ) {
                            Text(stringResource(R.string.scanner_take_photo_button))
                        }
                    }

                    TextButton(
                        onClick = {
                            showTimeoutTips = false
                            timeoutResetKey++
                            camera?.let { triggerCenterFocus(it) }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("timeout_dismiss_button"),
                    ) {
                        Text(stringResource(R.string.scanner_dismiss_button))
                    }
                }
            }
        }

        // Bottom controls: instructions + photo scan + manual entry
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
                    text = stringResource(R.string.scanner_instruction),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.scanner_autofocus_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.scanner_supported_formats),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                )

                Row(
                    modifier = Modifier.padding(top = 4.dp),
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
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("scanner_take_photo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.scanner_take_photo_button),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }

                    OutlinedButton(
                        onClick = onPickPhoto,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.5f),
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("scanner_pick_photo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.scanner_pick_photo_button),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }

                OutlinedButton(
                    onClick = onManualEntry,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.5f),
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("scanner_manual_entry_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.scanner_manual_entry_button),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun ScannerReticleOverlay(
    focusTapPoint: Offset?,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "scan_line")
    val scanProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scan_progress",
    )

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
        val boxWidth = (size.width * 0.80f).coerceAtMost(size.minDimension * 0.86f)
        val boxHeight = (boxWidth * 0.58f).coerceAtMost(size.height * 0.34f)
        val left = (size.width - boxWidth) / 2f
        val top = (size.height - boxHeight) / 2f - size.height * 0.05f
        val cornerRadius = CornerRadius(24f, 24f)

        drawRect(color = Color.Black.copy(alpha = 0.56f))
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(left, top),
            size = Size(boxWidth, boxHeight),
            cornerRadius = cornerRadius,
            blendMode = BlendMode.Clear,
        )

        // Subtle animated auto-read scan line inside guide box
        val lineY = top + 20f + (boxHeight - 40f) * scanProgress
        drawLine(
            color = DarkBrand.copy(alpha = 0.85f),
            start = Offset(left + 18f, lineY),
            end = Offset(left + boxWidth - 18f, lineY),
            strokeWidth = 4f,
            cap = StrokeCap.Round,
        )

        val bracketLen = boxHeight * 0.22f
        val strokeWidth = 8f
        val accent = Color.White

        // Top-left
        drawLine(accent, Offset(left, top + bracketLen), Offset(left, top + 12f), strokeWidth, StrokeCap.Round)
        drawLine(accent, Offset(left + 12f, top), Offset(left + bracketLen, top), strokeWidth, StrokeCap.Round)
        // Top-right
        drawLine(accent, Offset(left + boxWidth, top + bracketLen), Offset(left + boxWidth, top + 12f), strokeWidth, StrokeCap.Round)
        drawLine(accent, Offset(left + boxWidth - 12f, top), Offset(left + boxWidth - bracketLen, top), strokeWidth, StrokeCap.Round)
        // Bottom-left
        drawLine(accent, Offset(left, top + boxHeight - bracketLen), Offset(left, top + boxHeight - 12f), strokeWidth, StrokeCap.Round)
        drawLine(accent, Offset(left + 12f, top + boxHeight), Offset(left + bracketLen, top + boxHeight), strokeWidth, StrokeCap.Round)
        // Bottom-right
        drawLine(accent, Offset(left + boxWidth, top + boxHeight - bracketLen), Offset(left + boxWidth, top + boxHeight - 12f), strokeWidth, StrokeCap.Round)
        drawLine(accent, Offset(left + boxWidth - 12f, top + boxHeight), Offset(left + boxWidth - bracketLen, top + boxHeight), strokeWidth, StrokeCap.Round)

        // Brief visual focus ring when user taps to focus
        focusTapPoint?.let { point ->
            drawCircle(
                color = DarkBrand.copy(alpha = 0.9f),
                radius = 44f,
                center = point,
                style = Stroke(width = 4f),
            )
        }
    }
}

@Composable
private fun CameraUnavailableFallback(
    message: String,
    onTakePhoto: () -> Unit,
    onPickPhoto: () -> Unit,
    onManualEntry: () -> Unit,
) {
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
                Icon(
                    imageVector = Icons.Rounded.VideocamOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(36.dp),
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onTakePhoto,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("scanner_take_photo_button"),
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.scanner_take_photo_button))
                }
                OutlinedButton(
                    onClick = onPickPhoto,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("scanner_pick_photo_button"),
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.scanner_pick_photo_button))
                }
                OutlinedButton(
                    onClick = onManualEntry,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("scanner_manual_entry_button"),
                ) {
                    Icon(Icons.Rounded.Keyboard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.scanner_manual_entry_button))
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
private fun processBarcodeFrame(
    imageProxy: ImageProxy,
    scanner: BarcodeScanner,
    scanHandled: AtomicBoolean,
    onValidated: (BarcodeValidationResult) -> Unit,
) {
    if (scanHandled.get()) {
        imageProxy.close()
        return
    }
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }

    val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
    scanner.process(inputImage)
        .addOnSuccessListener { barcodes ->
            val result = extractFirstValidatedBarcode(barcodes)
            if (result != null) {
                onValidated(result)
            }
        }
        .addOnCompleteListener {
            imageProxy.close()
        }
}

private fun extractFirstValidatedBarcode(barcodes: List<Barcode>): BarcodeValidationResult? {
    for (barcode in barcodes) {
        val raw = barcode.rawValue?.trimStart('\u001D')?.trim().orEmpty()
        if (raw.isNotBlank()) {
            return BarcodeValidator.validate(raw, barcode.format)
        }
    }
    return null
}

@Composable
private fun PermissionDeniedContent(
    showOpenSettings: Boolean,
    photoMessage: String?,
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
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline,
                    shape = MaterialTheme.shapes.large,
                )
                .testTag("camera_permission_card"),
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
                        .background(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(18.dp),
                        ),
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
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(R.string.scanner_permission_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                if (photoMessage != null) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = photoMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Button(
                    onClick = if (showOpenSettings) onOpenSettings else onRequestPermission,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = SurfaceCard,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("permission_action_button"),
                ) {
                    Text(
                        text = stringResource(
                            if (showOpenSettings) {
                                R.string.scanner_open_settings_button
                            } else {
                                R.string.scanner_permission_grant_button
                            }
                        ),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onTakePhoto,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("scanner_take_photo_button"),
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.scanner_take_photo_button))
                    }
                    OutlinedButton(
                        onClick = onPickPhoto,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("scanner_pick_photo_button"),
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.scanner_pick_photo_button))
                    }
                }

                OutlinedButton(
                    onClick = onManualEntry,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("scanner_manual_entry_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.scanner_manual_entry_button),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                TextButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("scanner_close_button"),
                ) {
                    Text(stringResource(R.string.cancel_button))
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
