package com.ptpws.ikikasir.screens.scanner

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.Pose
import com.ptpws.ikikasir.commond.interfamily
import com.ptpws.ikikasir.core.util.ArModelFileHelper
import dev.romainguy.kotlin.math.Float3
import dev.romainguy.kotlin.math.Quaternion
import io.github.sceneview.ar.ARScene
import io.github.sceneview.ar.rememberARCameraNode
import io.github.sceneview.math.Position
import io.github.sceneview.math.Scale
import io.github.sceneview.node.ModelNode
import io.github.sceneview.node.Node
import io.github.sceneview.rememberCollisionSystem
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberNode
import io.github.sceneview.rememberNodes
import io.github.sceneview.rememberView
import java.io.File
import java.text.NumberFormat
import java.util.Locale

/**
 * Viewer AR Kamera (ARCore) untuk menampilkan model 3D berformat .glb hasil Blender
 * pada permukaan nyata (meja/lantai).
 */
@Composable
fun ArCoreModelViewerDialog(
    show: Boolean,
    productName: String,
    productPrice: Double? = null,
    modelUrl: String,
    onDismissRequest: () -> Unit
) {
    if (!show) return

    val context = LocalContext.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDenied by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionDenied = !granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Status ketersediaan ARCore
    val arAvailability = remember {
        try {
            ArCoreApk.getInstance().checkAvailability(context)
        } catch (e: Exception) {
            ArCoreApk.Availability.UNKNOWN_ERROR
        }
    }

    // Status unduhan/resolusi file .glb
    var isLoadingModel by remember(modelUrl) { mutableStateOf(true) }
    var downloadProgress by remember(modelUrl) { mutableFloatStateOf(0f) }
    var localModelFile by remember(modelUrl) { mutableStateOf<File?>(null) }
    var loadError by remember(modelUrl) { mutableStateOf<String?>(null) }
    var sessionError by remember { mutableStateOf<String?>(null) }
    var retryToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(modelUrl, retryToken) {
        isLoadingModel = true
        loadError = null
        downloadProgress = 0f
        val result = ArModelFileHelper.resolveModelFile(
            context = context,
            modelReference = modelUrl,
            onProgress = { progress -> downloadProgress = progress }
        )
        result.onSuccess { file ->
            localModelFile = file
            isLoadingModel = false
        }.onFailure { err ->
            loadError = err.message ?: "Gagal memuat file model 3D (.glb)."
            isLoadingModel = false
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F172A))
        ) {
            when {
                arAvailability.isUnsupported -> {
                    ArStatusFallbackContent(
                        icon = Icons.Outlined.ErrorOutline,
                        title = "ARCore Tidak Didukung",
                        message = "Perangkat ini belum mendukung Google ARCore untuk menampilkan objek 3D melalui kamera AR.",
                        actionLabel = "Tutup",
                        onAction = onDismissRequest
                    )
                }

                !hasCameraPermission -> {
                    ArStatusFallbackContent(
                        icon = Icons.Outlined.CameraAlt,
                        title = "Izin Kamera Diperlukan",
                        message = if (permissionDenied) {
                            "Akses kamera ditolak. Aktifkan izin kamera pada pengaturan aplikasi untuk membuka mode AR 3D."
                        } else {
                            "Izinkan akses kamera agar model 3D produk dapat ditampilkan di lingkungan nyata menggunakan ARCore."
                        },
                        actionLabel = if (permissionDenied) "Tutup" else "Izinkan Kamera",
                        onAction = {
                            if (permissionDenied) {
                                onDismissRequest()
                            } else {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        }
                    )
                }

                isLoadingModel -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF10B981),
                            strokeWidth = 4.dp,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Menyiapkan Model AR 3D...",
                            fontFamily = interfamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (downloadProgress > 0f && downloadProgress < 1f) {
                                "Mengunduh ${(downloadProgress * 100).toInt()}%"
                            } else {
                                "Memuat file .glb produk"
                            },
                            fontFamily = interfamily,
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }

                loadError != null -> {
                    ArStatusFallbackContent(
                        icon = Icons.Outlined.ErrorOutline,
                        title = "Gagal Memuat Model 3D",
                        message = loadError ?: "File .glb tidak dapat dibuka.",
                        actionLabel = "Coba Lagi",
                        onAction = { retryToken++ }
                    )
                }

                sessionError != null -> {
                    ArStatusFallbackContent(
                        icon = Icons.Outlined.ErrorOutline,
                        title = "Sesi ARCore Bermasalah",
                        message = sessionError ?: "Pastikan Google Play Services for AR sudah terpasang dan diperbarui.",
                        actionLabel = "Tutup",
                        onAction = onDismissRequest
                    )
                }

                localModelFile != null -> {
                    ArCoreSceneContent(
                        modelFile = localModelFile!!,
                        productName = productName,
                        productPrice = productPrice,
                        onClose = onDismissRequest,
                        onSessionError = { err -> sessionError = err }
                    )
                }
            }

            // Tombol tutup selalu tersedia saat loading / fallback
            if (localModelFile == null || !hasCameraPermission || arAvailability.isUnsupported || sessionError != null || loadError != null) {
                IconButton(
                    onClick = onDismissRequest,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(16.dp)
                        .size(42.dp)
                        .background(Color.White.copy(alpha = 0.16f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun ArCoreSceneContent(
    modelFile: File,
    productName: String,
    productPrice: Double?,
    onClose: () -> Unit,
    onSessionError: (String) -> Unit
) {
    val context = LocalContext.current
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val cameraNode = rememberARCameraNode(engine)
    val pivotNode = rememberNode(engine)
    val childNodes = rememberNodes { add(pivotNode) }
    val view = rememberView(engine)
    val collisionSystem = rememberCollisionSystem(view)

    val baseDistanceZ = -0.85f
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(-0.04f) }
    var zoomFactor by remember { mutableFloatStateOf(1f) }
    var rotationY by remember { mutableFloatStateOf(0f) }
    // Ukuran dunia (meter) yang terlihat di layar pada jarak |baseDistanceZ| agar geseran 1:1 dengan jari
    val projMatrix = remember { FloatArray(16) }
    var visibleWorldWidth by remember { mutableFloatStateOf(0.55f) }
    var visibleWorldHeight by remember { mutableFloatStateOf(1.15f) }

    var pendingModelNode by remember { mutableStateOf<ModelNode?>(null) }
    var activeModelNode by remember { mutableStateOf<ModelNode?>(null) }
    var isModelAttached by remember { mutableStateOf(false) }

    // Siapkan ModelNode dari file .glb (centerOrigin & scaleToUnits dipertahankan utuh di dalam pivotNode)
    LaunchedEffect(modelFile, modelLoader) {
        try {
            val instance = modelLoader.createModelInstance(modelFile)
            val modelNode = ModelNode(
                modelInstance = instance,
                scaleToUnits = 0.35f,
                centerOrigin = Position(0f, 0f, 0f),
                autoAnimate = true
            ).apply {
                isEditable = false
                isShadowCaster = false
                isShadowReceiver = false
            }

            if (modelNode.renderableNodes.isEmpty()) {
                onSessionError(
                    "File .glb berhasil dibuka, tetapi tidak berisi objek mesh 3D yang bisa dirender. Pastikan objek terseleksi saat export di Blender."
                )
                modelNode.destroy()
                return@LaunchedEffect
            }

            pendingModelNode = modelNode
            activeModelNode = modelNode

            Log.d(
                "ArCoreViewer",
                "Loaded GLB: ${modelFile.name} (${modelFile.length()} B), renderables=${modelNode.renderableNodes.size}, size=${modelNode.size}, scale=${modelNode.scale}, originOffset=${modelNode.position}"
            )
        } catch (e: Exception) {
            Log.e("ArCoreViewer", "Failed to load GLB", e)
            onSessionError(
                "Gagal membaca file model 3D (.glb): ${e.message ?: "Pastikan file hasil export Blender valid (glTF Binary .glb)."}"
            )
        }
    }

    DisposableEffect(pivotNode) {
        onDispose {
            activeModelNode?.let { node ->
                pivotNode.removeChildNode(node)
                node.destroy()
            }
            pendingModelNode = null
            activeModelNode = null
            isModelAttached = false
        }
    }

    val resetModelPosition = {
        offsetX = 0f
        offsetY = -0.04f
        zoomFactor = 1f
        rotationY = 0f
        Toast.makeText(context, "Posisi model AR direset", Toast.LENGTH_SHORT).show()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ARScene(
            modifier = Modifier.fillMaxSize(),
            childNodes = childNodes,
            engine = engine,
            view = view,
            modelLoader = modelLoader,
            collisionSystem = collisionSystem,
            cameraNode = cameraNode,
            planeRenderer = false,
            sessionConfiguration = { _, config ->
                config.depthMode = Config.DepthMode.DISABLED
                config.lightEstimationMode = Config.LightEstimationMode.ENVIRONMENTAL_HDR
                config.planeFindingMode = Config.PlaneFindingMode.DISABLED
            },
            onSessionUpdated = { _, updatedFrame ->
                // Tempelkan modelNode ke pivotNode SETELAH ARScene siap (hook onChildAdded aktif)
                val readyNode = pendingModelNode
                if (readyNode != null && !isModelAttached) {
                    pivotNode.addChildNode(readyNode)
                    pendingModelNode = null
                    isModelAttached = true
                    Log.d("ArCoreViewer", "Attached ModelNode to pivotNode inside ARScene!")
                }

                if (!isModelAttached) return@ARScene

                // Gunakan displayOrientedPose agar sumbu sesuai orientasi layar (tegak di portrait & landscape)
                // bukan sensor kamera landscape yang miring 90°.
                val arCamera = updatedFrame.camera
                arCamera.getProjectionMatrix(projMatrix, 0, 0.1f, 100f)
                val depth = kotlin.math.abs(baseDistanceZ)
                if (kotlin.math.abs(projMatrix[0]) > 0.01f && kotlin.math.abs(projMatrix[5]) > 0.01f) {
                    visibleWorldWidth = (2f * depth) / kotlin.math.abs(projMatrix[0])
                    visibleWorldHeight = (2f * depth) / kotlin.math.abs(projMatrix[5])
                }

                val camPose = arCamera.displayOrientedPose
                val targetPose = camPose.compose(
                    Pose.makeTranslation(offsetX, offsetY, baseDistanceZ)
                )
                val camQuat = Quaternion(camPose.qx(), camPose.qy(), camPose.qz(), camPose.qw())
                val spinQuat = Quaternion.fromAxisAngle(Float3(0f, 1f, 0f), rotationY)
                pivotNode.position = Position(targetPose.tx(), targetPose.ty(), targetPose.tz())
                pivotNode.quaternion = camQuat * spinQuat
                pivotNode.scale = Scale(zoomFactor, zoomFactor, zoomFactor)
            },
            onSessionFailed = { exception ->
                onSessionError(
                    exception.localizedMessage
                        ?: "Tidak dapat memulai ARCore. Pastikan Google Play Services for AR terpasang."
                )
            }
        )

        // Overlay gestur: geser 1 jari untuk pindah posisi (1:1 mengikuti arah jari), cubit untuk zoom, putar 2 jari untuk rotasi
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isModelAttached) {
                    if (!isModelAttached) return@pointerInput
                    detectTransformGestures { _, pan, zoom, rotation ->
                        val widthPx = size.width.toFloat().coerceAtLeast(1f)
                        val heightPx = size.height.toFloat().coerceAtLeast(1f)

                        val dx = (pan.x / widthPx) * visibleWorldWidth
                        val dy = -(pan.y / heightPx) * visibleWorldHeight
                        val maxX = visibleWorldWidth * 0.45f
                        val maxY = visibleWorldHeight * 0.45f

                        offsetX = (offsetX + dx).coerceIn(-maxX, maxX)
                        offsetY = (offsetY + dy).coerceIn(-maxY, maxY)
                        zoomFactor = (zoomFactor * zoom).coerceIn(0.35f, 2.8f)
                        rotationY = (rotationY + rotation) % 360f
                    }
                }
        )

        // Header Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(42.dp)
                    .background(Color.Black.copy(alpha = 0.45f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Tutup AR",
                    tint = Color.White
                )
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = 10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = productName.ifBlank { "Mode AR 3D" },
                        fontFamily = interfamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (productPrice != null && productPrice > 0.0) {
                        val formatted = remember(productPrice) {
                            "Rp ${NumberFormat.getNumberInstance(Locale("id", "ID")).format(productPrice.toLong())}"
                        }
                        Text(
                            text = formatted,
                            fontFamily = interfamily,
                            fontSize = 11.sp,
                            color = Color(0xFF6EE7B7),
                            maxLines = 1
                        )
                    }
                }
            }

            IconButton(
                onClick = { resetModelPosition() },
                enabled = isModelAttached,
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        if (isModelAttached) Color.Black.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.2f),
                        CircleShape
                    )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "Reset Posisi AR",
                    tint = if (isModelAttached) Color.White else Color.White.copy(alpha = 0.4f)
                )
            }
        }

        // Bottom Hint Pill
        val hintText = if (isModelAttached) {
            "Geser 1 jari untuk memindahkan • Cubit untuk zoom • Putar dengan 2 jari"
        } else {
            "Memuat model 3D di depan kamera..."
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            shape = RoundedCornerShape(18.dp),
            color = Color.Black.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            if (isModelAttached) Color(0xFF10B981).copy(alpha = 0.25f)
                            else Color(0xFF6366F1).copy(alpha = 0.25f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ViewInAr,
                        contentDescription = null,
                        tint = if (isModelAttached) Color(0xFF34D399) else Color(0xFFA5B4FC),
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = hintText,
                    fontFamily = interfamily,
                    fontSize = 12.sp,
                    color = Color.White,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun ArStatusFallbackContent(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.12f),
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF34D399),
                    modifier = Modifier.size(36.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = title,
            fontFamily = interfamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            fontFamily = interfamily,
            fontSize = 13.5.sp,
            color = Color.White.copy(alpha = 0.78f),
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onAction,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF05A66B))
        ) {
            Text(
                text = actionLabel,
                fontFamily = interfamily,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}
