package com.omoide.app.ui.capture

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.omoide.app.ui.theme.OmoideBlack
import com.omoide.app.ui.theme.OmoideSurfaceElevated
import com.omoide.app.ui.theme.OmoideTextPrimary
import com.omoide.app.ui.theme.OmoideTextSecondary
import com.omoide.app.ui.theme.OmoideWhite

@Composable
fun CameraCaptureDialog(
  onDismiss: () -> Unit,
  onPhotoCaptured: (Uri) -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var hasCameraPerm by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED,
    )
  }
  val permLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted -> hasCameraPerm = granted }

  LaunchedEffect(Unit) {
    if (!hasCameraPerm) permLauncher.launch(Manifest.permission.CAMERA)
  }

  var useFrontCamera by remember { mutableStateOf(false) }
  var isCapturing by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }
  val imageCapture = remember {
    ImageCapture.Builder()
      .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
      .build()
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(OmoideBlack),
    ) {
      if (!hasCameraPerm) {
        Column(
          modifier = Modifier
            .align(Alignment.Center)
            .padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text("Camera access is needed to snap a memory", color = OmoideTextPrimary, fontSize = 16.sp)
          Button(
            onClick = { permLauncher.launch(Manifest.permission.CAMERA) },
            colors = ButtonDefaults.buttonColors(containerColor = OmoideWhite, contentColor = OmoideBlack),
          ) {
            Text("Allow Camera")
          }
          Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(containerColor = OmoideSurfaceElevated),
          ) {
            Text("Cancel", color = OmoideTextSecondary)
          }
        }
      } else {
        val previewView = remember { PreviewView(context) }

        DisposableEffect(useFrontCamera, lifecycleOwner) {
          val future = ProcessCameraProvider.getInstance(context)
          val executor = ContextCompat.getMainExecutor(context)
          var boundProvider: ProcessCameraProvider? = null
          future.addListener(
            {
              runCatching {
                val provider = future.get()
                boundProvider = provider
                val preview = Preview.Builder().build().also {
                  it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = if (useFrontCamera) {
                  CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                  CameraSelector.DEFAULT_BACK_CAMERA
                }
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
              }.onFailure { err ->
                errorText = err.localizedMessage ?: "Camera unavailable"
              }
            },
            executor,
          )
          onDispose {
            runCatching { boundProvider?.unbindAll() }
          }
        }

        AndroidView(
          factory = { previewView },
          modifier = Modifier.fillMaxSize(),
        )

        // Top controls
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(42.dp)
              .clip(CircleShape)
              .background(Color.Black.copy(alpha = 0.55f)),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = "Close camera", tint = Color.White)
          }
          Text(
            text = "STAMP CAMERA",
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 13.sp,
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .background(Color.Black.copy(alpha = 0.45f))
              .padding(horizontal = 12.dp, vertical = 6.dp),
          )
          IconButton(
            onClick = { useFrontCamera = !useFrontCamera },
            modifier = Modifier
              .size(42.dp)
              .clip(CircleShape)
              .background(Color.Black.copy(alpha = 0.55f)),
          ) {
            Icon(Icons.Rounded.Cameraswitch, contentDescription = "Flip camera", tint = Color.White)
          }
        }

        errorText?.let { msg ->
          Text(
            text = msg,
            color = OmoideWhite,
            modifier = Modifier
              .align(Alignment.Center)
              .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
              .padding(14.dp),
          )
        }

        // Shutter button
        Box(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(bottom = 28.dp),
        ) {
          Box(
            modifier = Modifier
              .size(78.dp)
              .clip(CircleShape)
              .border(4.dp, Color.White, CircleShape)
              .padding(6.dp)
              .clip(CircleShape)
              .background(if (isCapturing) Color(0xFF666666) else Color.White)
              .clickable(enabled = !isCapturing) {
                isCapturing = true
                val values = ContentValues().apply {
                  put(MediaStore.MediaColumns.DISPLAY_NAME, "OMOIDE_${System.currentTimeMillis()}.jpg")
                  put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Omoide")
                  }
                }
                val outputOptions = ImageCapture.OutputFileOptions.Builder(
                  context.contentResolver,
                  MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                  values,
                ).build()
                imageCapture.takePicture(
                  outputOptions,
                  ContextCompat.getMainExecutor(context),
                  object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                      isCapturing = false
                      outputFileResults.savedUri?.let(onPhotoCaptured)
                      onDismiss()
                    }

                    override fun onError(exception: ImageCaptureException) {
                      isCapturing = false
                      errorText = exception.localizedMessage ?: "Capture failed"
                    }
                  },
                )
              },
          )
        }
      }
    }
  }
}
