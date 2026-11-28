package com.tuapp.imageeditor.ui

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tuapp.imageeditor.R

@Composable
fun EditorScreen(
    darkTheme: Boolean = isSystemInDarkTheme(),
    onToggleTheme: () -> Unit = {}
) {
    val viewModel: EditorViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var painting by remember { mutableStateOf(false) }
    val strokes = remember { mutableStateListOf<MaskStroke>() }

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearError()
    }

    // Al cambiar de imagen se descarta cualquier máscara en curso
    LaunchedEffect(uiState.image) {
        strokes.clear()
        painting = false
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri -> if (uri != null) viewModel.loadImage(uri) }
    )

    val image = uiState.image
    val busy = uiState.isProcessing

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Welcome to the AI-powered image editor",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ThemeToggle(darkTheme = darkTheme, onToggle = onToggleTheme)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (image != null) {
                    ImagePreview(
                        bitmap = image,
                        painting = painting,
                        strokes = strokes,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Sin imagen",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Pulsa «Selecciona una imagen» para empezar",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (busy) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ComposeColor.Black.copy(alpha = 0.4f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = ComposeColor.White)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Procesando…",
                                color = ComposeColor.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (painting) {
                Text(
                    text = "Pinta sobre la zona que quieres eliminar",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (image != null && strokes.isNotEmpty()) {
                                viewModel.eraseObject(buildMask(image, strokes))
                            }
                            painting = false
                            strokes.clear()
                        },
                        enabled = image != null && strokes.isNotEmpty() && !busy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Aplicar borrado")
                    }
                    OutlinedButton(
                        onClick = {
                            painting = false
                            strokes.clear()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancelar")
                    }
                }
            } else {
                Button(
                    onClick = { imagePickerLauncher.launch("image/*") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy
                ) {
                    Text(if (image == null) "Selecciona una imagen" else "Elegir otra imagen")
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            strokes.clear()
                            painting = true
                        },
                        modifier = Modifier.weight(1f),
                        enabled = image != null && !busy
                    ) {
                        Text("Borrar objeto")
                    }
                    OutlinedButton(
                        onClick = viewModel::upscaleImage,
                        modifier = Modifier.weight(1f),
                        enabled = image != null && !busy
                    ) {
                        Text("Escalar x4")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = viewModel::recognizeText,
                        modifier = Modifier.weight(1f),
                        enabled = image != null && !busy
                    ) {
                        Text("Reconocer texto")
                    }
                    OutlinedButton(
                        onClick = viewModel::enhance,
                        modifier = Modifier.weight(1f),
                        enabled = image != null && !busy
                    ) {
                        Text("Mejorar color")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    val ocrText = uiState.ocrText
    if (ocrText != null) {
        AlertDialog(
            onDismissRequest = viewModel::clearOcr,
            title = { Text("Texto reconocido") },
            text = {
                Text(
                    text = ocrText,
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::clearOcr) { Text("Cerrar") }
            }
        )
    }
}

/**
 * Muestra la imagen ajustada al contenedor y, en modo borrado, pinta la máscara con el dedo.
 */
@Composable
private fun ImagePreview(
    bitmap: Bitmap,
    painting: Boolean,
    strokes: SnapshotStateList<MaskStroke>,
    modifier: Modifier = Modifier
) {
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }

    val scale = if (containerSize.width == 0 || containerSize.height == 0) {
        1f
    } else {
        minOf(
            containerSize.width.toFloat() / bitmap.width,
            containerSize.height.toFloat() / bitmap.height
        )
    }
    val offsetX = (containerSize.width - bitmap.width * scale) / 2f
    val offsetY = (containerSize.height - bitmap.height * scale) / 2f

    val brushRadiusImage = bitmap.width * BRUSH_RADIUS_RATIO
    val brushRadiusScreen = brushRadiusImage * scale

    fun toImageCoordinates(position: Offset) = Offset(
        ((position.x - offsetX) / scale).coerceIn(0f, bitmap.width - 1f),
        ((position.y - offsetY) / scale).coerceIn(0f, bitmap.height - 1f)
    )

    Box(modifier = modifier.onSizeChanged { containerSize = it }) {
        Image(
            bitmap = imageBitmap,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (painting) {
                        Modifier.pointerInput(bitmap, scale, offsetX, offsetY) {
                            detectDragGestures(
                                onDragStart = { position ->
                                    strokes.add(
                                        MaskStroke().apply { points.add(toImageCoordinates(position)) }
                                    )
                                },
                                onDrag = { change, _ ->
                                    strokes.lastOrNull()?.points?.add(toImageCoordinates(change.position))
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            for (stroke in strokes) {
                for (point in stroke.points) {
                    drawCircle(
                        color = ComposeColor(0x66FF3B30),
                        radius = brushRadiusScreen,
                        center = Offset(point.x * scale + offsetX, point.y * scale + offsetY)
                    )
                }
            }
        }
    }
}

/** Trazos de la máscara, guardados en coordenadas de la imagen original. */
private class MaskStroke {
    val points = mutableStateListOf<Offset>()
}

/** Genera una máscara blanca sobre negro con el mismo tamaño que la imagen. */
private fun buildMask(bitmap: Bitmap, strokes: List<MaskStroke>): Bitmap {
    val mask = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(mask)
    canvas.drawColor(AndroidColor.BLACK)
    val paint = Paint().apply {
        color = AndroidColor.WHITE
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    val radius = bitmap.width * BRUSH_RADIUS_RATIO
    for (stroke in strokes) {
        for (point in stroke.points) {
            canvas.drawCircle(point.x, point.y, radius, paint)
        }
    }
    return mask
}

/**
 * Interruptor sol/luna con indicador deslizante.
 */
@Composable
private fun ThemeToggle(
    darkTheme: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (darkTheme) 22.dp else 0.dp,
        label = "themeThumbOffset"
    )
    val trackColor by animateColorAsState(
        targetValue = if (darkTheme) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        label = "themeTrackColor"
    )

    Surface(
        onClick = onToggle,
        shape = CircleShape,
        color = trackColor,
        modifier = modifier
            .width(64.dp)
            .height(34.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_sun),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Icon(
                    painter = painterResource(R.drawable.ic_moon),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(26.dp)
                    .shadow(2.dp, CircleShape)
                    .background(MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(
                        if (darkTheme) R.drawable.ic_moon else R.drawable.ic_sun
                    ),
                    contentDescription = stringResource(
                        if (darkTheme) R.string.switch_to_light_theme else R.string.switch_to_dark_theme
                    ),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private const val BRUSH_RADIUS_RATIO = 0.03f
