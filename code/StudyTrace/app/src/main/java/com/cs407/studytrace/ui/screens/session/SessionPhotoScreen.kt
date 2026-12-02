package com.cs407.studytrace.ui.screens.session

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cs407.studytrace.R
import com.cs407.studytrace.ui.components.ErrorMessage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Step 3 of study session: Take a photo of study notes using CameraX
@Composable
fun SessionPhotoScreen(
    onContinue: (photoPath: String?) -> Unit,
    onDiscard: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Check if the user already granted camera permission
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    var permissionRequested by rememberSaveable { mutableStateOf(false) }

    // Launcher to pop up runtime permission dialog
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
        permissionRequested = true
    }

    // When returning from Settings screen, check if permission was changed
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionRequested) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Whether the discard dialog is open
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    var capturedPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var isCapturing by remember { mutableStateOf(false) }
    var errorMessageRes by rememberSaveable { mutableStateOf<Int?>(null) }

    // CameraX ImageCapture use case to take photos
    val imageCapture = remember { ImageCapture.Builder().build() }

    // Back asks before throwing the session away
    BackHandler { showDiscardDialog = true }

    SessionScaffold(
        title = stringResource(R.string.session_photo_title),
        navigationIcon = Icons.Filled.Close,
        navigationLabel = stringResource(R.string.session_close),
        onNavigate = { showDiscardDialog = true },
    ) {
        SessionHeader(
            eyebrow = stringResource(R.string.session_photo_eyebrow),
            heading = stringResource(R.string.session_photo_heading),
            subtitle = stringResource(R.string.session_photo_subtitle),
        )

        // Camera preview or the photo that was taken
        OutlinedCard(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (capturedPhotoPath != null) {
                    // Show preview of the captured photo
                    val bitmap = remember(capturedPhotoPath) {
                        BitmapFactory.decodeFile(capturedPhotoPath)?.asImageBitmap()
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = stringResource(R.string.captured_study_notes),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                } else if (hasCameraPermission) {
                    // Show live camera preview using CameraX PreviewView
                    AndroidView(
                        factory = { ctx ->
                            val previewView = PreviewView(ctx)
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                            cameraProviderFuture.addListener({
                                val cameraProvider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                try {
                                    cameraProvider.unbindAll()
                                    cameraProvider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        imageCapture
                                    )
                                } catch (_: Exception) {
                                    errorMessageRes = R.string.session_photo_camera_error
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    // Permission denied UI with button to open system settings
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.error,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.camera_permission_needed),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.camera_permission_rationale),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                }
                                context.startActivity(intent)
                            },
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(stringResource(R.string.camera_open_settings))
                        }
                    }
                }

                if (isCapturing) {
                    val capturingDescription = stringResource(R.string.session_photo_capturing)
                    CircularProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .semantics {
                                contentDescription = capturingDescription
                                liveRegion = LiveRegionMode.Polite
                            },
                    )
                }
            }
        }

        errorMessageRes?.let { resId ->
            ErrorMessage(
                message = stringResource(resId),
                onDismiss = { errorMessageRes = null },
            )
        }

        // Action buttons: Take Photo vs Retake Photo
        if (capturedPhotoPath == null) {
            OutlinedButton(
                onClick = {
                    if (hasCameraPermission && !isCapturing) {
                        errorMessageRes = null
                        isCapturing = true
                        takePhoto(
                            context = context,
                            imageCapture = imageCapture,
                            onPhotoSaved = { path ->
                                isCapturing = false
                                errorMessageRes = null
                                capturedPhotoPath = path
                            },
                            onError = {
                                isCapturing = false
                                errorMessageRes = R.string.session_photo_capture_error
                            }
                        )
                    }
                },
                enabled = hasCameraPermission && !isCapturing,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(stringResource(R.string.session_take_photo))
            }
        } else {
            OutlinedButton(
                onClick = {
                    // Discard photo and open camera again
                    errorMessageRes = null
                    capturedPhotoPath?.let { File(it).delete() }
                    capturedPhotoPath = null
                },
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(stringResource(R.string.session_retake_photo))
            }
        }

        // Continue to the review step
        Button(
            onClick = { onContinue(capturedPhotoPath) },
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(stringResource(R.string.session_continue_review))
        }
    }

    // Confirm before discarding
    if (showDiscardDialog) {
        DiscardSessionDialog(
            onConfirm = {
                showDiscardDialog = false
                capturedPhotoPath?.let { File(it).delete() }
                onDiscard()
            },
            onDismiss = { showDiscardDialog = false },
        )
    }
}

// Save captured photo to app's internal filesDir
private fun takePhoto(
    context: Context,
    imageCapture: ImageCapture,
    onPhotoSaved: (String) -> Unit,
    onError: () -> Unit
) {
    val photoDir = File(context.filesDir, "session_photos").apply { mkdirs() }
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val photoFile = File(photoDir, "session_$timeStamp.jpg")

    val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

    imageCapture.takePicture(
        outputOptions,
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                onPhotoSaved(photoFile.absolutePath)
            }

            override fun onError(exception: ImageCaptureException) {
                onError()
            }
        }
    )
}
